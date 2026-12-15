package br.com.reserva.bloqueio;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.logging.Logger;

import br.com.reserva.bloqueio.records.PedidoDeBloqueio;
import br.com.reserva.bloqueio.records.ReservasAfetadas;
import br.com.reserva.comum.Intervalo;
import br.com.reserva.comum.Transacao;
import br.com.reserva.comum.excecoes.AcessoNegadoException;
import br.com.reserva.comum.excecoes.NaoEncontradoException;
import br.com.reserva.comum.excecoes.RegraNegocioException;
import br.com.reserva.comum.log.Eventos;
import br.com.reserva.reserva.Reserva;
import br.com.reserva.reserva.ReservaDAO;
import br.com.reserva.sala.Sala;
import br.com.reserva.sala.SalaDAO;
import br.com.reserva.usuario.Usuario;

public class BloqueioService {

	private static final Logger LOG = Logger.getLogger(BloqueioService.class.getName());
	private static final String SALA_NAO_EXISTE = "A sala não existe.";

	private final Clock clock;

	private final SalaDAO salaDAO = new SalaDAO();
	private final ReservaDAO reservaDAO = new ReservaDAO();
	private final BloqueioDAO bloqueioDAO = new BloqueioDAO();

	public BloqueioService(Clock clock) {
		this.clock = clock;
	}

	public ReservasAfetadas previa(PedidoDeBloqueio pedido, Usuario usuario) {
		exigirAdministrador(usuario);
		return Transacao.ler(session -> {
			Sala sala = salaDAO.buscarPorId(session, pedido.salaId())
					.orElseThrow(() -> new NaoEncontradoException(SALA_NAO_EXISTE));
			Instant inicio = sala.instante(pedido.inicio().toLocalDate(), pedido.inicio().toLocalTime());
			Instant fim = sala.instante(pedido.fim().toLocalDate(), pedido.fim().toLocalTime());
			validar(inicio, fim, pedido.motivo(), usuario);
			return new ReservasAfetadas(sala,
					reservaDAO.buscarConfirmadasNoPeriodo(session, sala.getId(), inicio, fim));
		});
	}

	public ReservasAfetadas bloquear(PedidoDeBloqueio pedido, Usuario usuario) {
		exigirAdministrador(usuario);
		Sala sala = Transacao.ler(session -> salaDAO.buscarPorId(session, pedido.salaId()))
				.orElseThrow(() -> new NaoEncontradoException(SALA_NAO_EXISTE));
		Instant inicio = sala.instante(pedido.inicio().toLocalDate(), pedido.inicio().toLocalTime());
		Instant fim = sala.instante(pedido.fim().toLocalDate(), pedido.fim().toLocalTime());
		return new ReservasAfetadas(sala, bloquear(sala.getId(), inicio, fim, pedido.motivo(), usuario));
	}

	public List<Reserva> listarReservasAfetadas(Long salaId, Instant inicio, Instant fim) {
		return Transacao.ler(session -> reservaDAO.buscarConfirmadasNoPeriodo(session, salaId, inicio, fim));
	}

	public List<Reserva> bloquear(Long salaId, Instant inicio, Instant fim, String motivo, Usuario usuario) {
		List<Reserva> afetadas = Transacao.executar(session -> {
			validar(inicio, fim, motivo, usuario);

			Sala sala = salaDAO.buscaUmETravaSala(session, salaId)
					.orElseThrow(() -> new NaoEncontradoException(SALA_NAO_EXISTE));

			List<Reserva> canceladas = reservaDAO.buscarConfirmadasNoPeriodo(session, salaId, inicio, fim);
			canceladas.forEach(r -> r.cancelar());

			session.persist(new Bloqueio(inicio, fim, motivo, sala));
			return canceladas;
		});
		Eventos.registrar("Sala " + salaId + " bloqueada de " + inicio + " a " + fim + ": " + afetadas.size()
				+ " reserva(s) cancelada(s), administrador " + usuario.getId() + ". Motivo: " + motivo);
		notificarDonos(afetadas, motivo);
		return afetadas;
	}

	public void excluir(Long bloqueioId, Usuario usuario) {
		exigirAdministrador(usuario);
		Transacao.executarSemRetorno(session -> {

			Bloqueio bloqueio = bloqueioDAO.buscaPorId(session, bloqueioId)
					.orElseThrow(() -> new NaoEncontradoException("Bloqueio não existe."));

			if (bloqueio.getFimUtc().isBefore(clock.instant())) {
				throw new RegraNegocioException("O bloqueio já terminou.");
			}

			session.delete(bloqueio);
		});
		Eventos.registrar("Bloqueio " + bloqueioId + " excluido.");
	}

	private void validar(Instant inicio, Instant fim, String motivo, Usuario usuario) {
		exigirAdministrador(usuario);

		if (!new Intervalo(inicio, fim).fimDepoisDoInicio()) {
			throw new RegraNegocioException("O fim deve ser depois do inicio.");
		}

		if (inicio.isBefore(clock.instant())) {
			throw new RegraNegocioException("O início não pode estar no passado.");
		}

		if (motivo == null || motivo.isBlank()) {
			throw new RegraNegocioException("O motivo deve ser informado.");
		}
	}

	private void exigirAdministrador(Usuario usuario) {
		if (!usuario.ehAdministrador()) {
			throw new AcessoNegadoException();
		}
	}

	private void notificarDonos(List<Reserva> canceladas, String motivo) {
		for (Reserva reserva : canceladas) {
			LOG.info("Notificação para " + reserva.getUsuario().getNome() + ": a reserva '" + reserva.getTitulo()
					+ "' foi cancelada por bloqueio da sala (" + motivo + ").");
		}
	}
}
