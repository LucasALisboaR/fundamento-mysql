package br.com.reserva.sala;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Logger;

import org.hibernate.Session;

import br.com.reserva.bloqueio.BloqueioService;
import br.com.reserva.comum.Transacao;
import br.com.reserva.comum.excecoes.AcessoNegadoException;
import br.com.reserva.comum.excecoes.NaoEncontradoException;
import br.com.reserva.comum.excecoes.RegraNegocioException;
import br.com.reserva.comum.log.Eventos;
import br.com.reserva.recurso.Recurso;
import br.com.reserva.recurso.RecursoDAO;
import br.com.reserva.reserva.Reserva;
import br.com.reserva.reserva.ReservaDAO;
import br.com.reserva.usuario.Usuario;

public class SalaService {
	private final SalaDAO salaDAO = new SalaDAO();
	private final RecursoDAO recursoDAO = new RecursoDAO();
	private final ReservaDAO reservaDAO = new ReservaDAO();
	private final Clock clock;
	public static final Duration LIMITE_CHECKIN = Duration.ofMinutes(16);
	private static final Logger LOG = Logger.getLogger(BloqueioService.class.getName());

	public SalaService(Clock clock) {
		this.clock = clock;
	}

	public List<Sala> listarTodas() {
		return Transacao.ler(salaDAO::listarTodas);
	}

	public Optional<Sala> buscar(Long id) {
		return Transacao.ler(session -> salaDAO.buscarPorId(session, id));
	}

	public Sala criar(String nome, Integer capacidade, ZoneId fuso, LocalTime abertura, LocalTime fechamento,
			Set<DayOfWeek> diasFuncionamento, Set<Long> recursoIds, Usuario usuario) {
		Sala criada = Transacao.executar(session -> {
			if (!usuario.ehAdministrador()) {
				throw new AcessoNegadoException();
			}

			validar(nome, capacidade, fuso, abertura, fechamento, diasFuncionamento);

			Sala sala = new Sala(nome.trim(), capacidade, fuso, abertura, fechamento);
			for (DayOfWeek dia : diasFuncionamento) {
				sala.addDiaFuncionamento(dia);
			}

			aplicarRecursos(session, sala, recursoIds);

			session.persist(sala);
			return sala;
		});
		Eventos.registrar("Sala " + criada.getId() + " (\"" + criada.getNome() + "\") criada.");
		return criada;
	}

	public Sala editar(String novoNome, Integer novaCapacidade, Set<Long> recursoIds, ZoneId novoFuso,
			LocalTime novaAbertura, LocalTime novoFechamento, List<DayOfWeek> novosDiasFuncionamento, Long salaId,
			Usuario usuario) {

		Sala editada = Transacao.executar(session -> {
			if (!usuario.ehAdministrador()) {
				throw new AcessoNegadoException();
			}

			Sala sala = salaDAO.buscaUmETravaSala(session, salaId)
					.orElseThrow(() -> new NaoEncontradoException("A sala não existe"));

			Instant agora = clock.instant();
			List<Reserva> reservas = reservaDAO.buscarFuturasConfirmadasDaSala(session, salaId, agora);

			if (novoFuso != null && !novoFuso.equals(sala.getFuso()) && !reservas.isEmpty()) {
				throw new RegraNegocioException("Não é possível trocar o fuso de uma sala com reservas futuras.");
			}

			if (novoNome != null && !novoNome.isBlank())
				sala.setNome(novoNome);
			if (novaCapacidade != null)
				sala.setCapacidade(novaCapacidade);
			if (novoFuso != null)
				sala.setFuso(novoFuso);
			if (novaAbertura != null)
				sala.setAbertura(novaAbertura);
			if (novoFechamento != null)
				sala.setFechamento(novoFechamento);
			if (novosDiasFuncionamento != null) {
				sala.limpaDiasDeFuncionamento();
				novosDiasFuncionamento.forEach(sala::addDiaFuncionamento);
			}

			validar(sala.getNome(), sala.getCapacidade(), sala.getFuso(), sala.getAbertura(), sala.getFechamento(),
					sala.getDiasFuncionamento());

			long impedidas = reservas.stream().filter(r -> !sala.comporta(r)).count();
			if (impedidas > 0) {
				throw new RegraNegocioException(
						"A alteração deixaria " + impedidas + " reserva(s) futura(s) fora das regras da sala.");
			}

			aplicarRecursos(session, sala, recursoIds);

			session.persist(sala);
			return sala;
		});
		Eventos.registrar("Sala " + editada.getId() + " (\"" + editada.getNome() + "\") editada.");
		return editada;
	}

	public void deletar(Long salaId, Usuario usuario) {
		Sala criada = Transacao.executar(session -> {
			if (!usuario.ehAdministrador()) {
				throw new AcessoNegadoException();
			}

			Sala sala = salaDAO.buscaUmETravaSala(session, salaId)
					.orElseThrow(() -> new NaoEncontradoException("A sala não existe"));

			Instant agora = clock.instant();
			List<Reserva> reservas = reservaDAO.buscarFuturasConfirmadasDaSala(session, salaId, agora);
			for (Reserva reserva : reservas) {
				if (reserva.podeSerAlterada(agora))
					reserva.cancelar();
			}

			// esse delete quebra por conta da ligação fk da sala com reservas
			session.delete(sala);
			notificarDonos(reservas);
			return sala;
		});
		Eventos.registrar("Sala " + criada.getId() + " (\"" + criada.getNome() + "\") criada.");
	}

	public void validar(String nome, Integer capacidade, ZoneId fuso, LocalTime abertura, LocalTime fechamento,
			Set<DayOfWeek> diasFuncionamento) {

		if (nome == null || nome.isBlank()) {
			throw new RegraNegocioException("O nome da sala deve ser informado.");
		}

		if (nome.trim().length() > 120) {
			throw new RegraNegocioException("O nome da sala não pode passar de 120 caracteres.");
		}

		if (capacidade == null || capacidade < 1) {
			throw new RegraNegocioException("A capacidade da sala deve ser de pelo menos 1.");
		}

		if (fuso == null) {
			throw new RegraNegocioException("O fuso da sala deve ser informado.");
		}

		if (abertura == null) {
			throw new RegraNegocioException("A hora de abertura da sala deve ser informada.");
		}

		if (fechamento == null) {
			throw new RegraNegocioException("A hora de fechamento da sala deve ser informada.");
		}

		if (!fechamento.isAfter(abertura)) {
			throw new RegraNegocioException("A hora de fechamento da sala deve ser posterior que a hora de abertura.");
		}

		if (abertura.getMinute() % 15 != 0 || abertura.getSecond() != 0 || fechamento.getMinute() % 15 != 0
				|| fechamento.getSecond() != 0) {
			throw new RegraNegocioException("Os horários de abertura e fechamento devem ser múltiplos de 15 minutos.");
		}

		if (diasFuncionamento == null || diasFuncionamento.isEmpty()) {
			throw new RegraNegocioException("A sala deve ter seus dias de funcionamento informados.");
		}

	}

	private void aplicarRecursos(Session session, Sala sala, Set<Long> recursoIds) {
		Set<Long> ids = recursoIds != null ? recursoIds : Set.of();
		List<Recurso> recursos = recursoDAO.buscarPorIds(session, ids);
		if (recursos.size() != ids.size()) {
			throw new NaoEncontradoException("Recurso não encontrado.");
		}
		sala.zeraRecursos();
		for (Recurso recurso : recursos) {
			sala.addRecurso(recurso);
		}
	}
	
	private void notificarDonos(List<Reserva> canceladas) {
		for (Reserva reserva : canceladas) {
			LOG.info("Notificação para " + reserva.getUsuario().getNome() + ": a reserva '" + reserva.getTitulo()
					+ "' foi cancelada pois a sala da reserva foi fechada por tempo indeterminado.");
		}
	}

}
