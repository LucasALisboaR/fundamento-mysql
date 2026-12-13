package br.com.reserva.sala;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.hibernate.Session;

import br.com.reserva.comum.AcessoNegadoException;
import br.com.reserva.comum.NaoEncontradoException;
import br.com.reserva.comum.RegraNegocioException;
import br.com.reserva.comum.Transacao;
import br.com.reserva.comum.log.Eventos;
import br.com.reserva.recurso.Recurso;
import br.com.reserva.recurso.RecursoDAO;
import br.com.reserva.usuario.Usuario;

public class SalaService {
	private final SalaDAO salaDAO = new SalaDAO();
	private final RecursoDAO recursoDAO = new RecursoDAO();

	public List<Sala> listarTodas() {
		return Transacao.ler(salaDAO::listarTodas);
	}

	public Optional<Sala> buscar(Long id) {
		return Transacao.ler(session -> salaDAO.buscarPorId(session, id));
	}

	public Sala criar(String nome, Integer capacidade, ZoneId fuso, LocalTime abertura,
			LocalTime fechamento, Set<DayOfWeek> diasFuncionamento, Set<Long> recursoIds, Usuario usuario) {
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

	public void definirRecursos(Long salaId, Set<Long> recursoIds, Usuario usuario) {
		Transacao.executarSemRetorno(session -> {
			if (!usuario.ehAdministrador()) {
				throw new AcessoNegadoException();
			}

			if (salaId == null) {
				throw new RegraNegocioException("Informe a sala que deseja adicionar recurso.");
			}

			Sala sala = salaDAO.buscarPorId(session, salaId)
					.orElseThrow(() -> new NaoEncontradoException("A sala informada não existe"));

			aplicarRecursos(session, sala, recursoIds);
		});
		Eventos.registrar("Recursos da sala " + salaId + " definidos: " + recursoIds + ".");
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

}
