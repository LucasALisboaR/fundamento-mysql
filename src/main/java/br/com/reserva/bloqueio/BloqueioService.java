package br.com.reserva.bloqueio;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.logging.Logger;

import br.com.reserva.comum.AcessoNegadoException;
import br.com.reserva.comum.Intervalo;
import br.com.reserva.comum.NaoEncontradoException;
import br.com.reserva.comum.RegraNegocioException;
import br.com.reserva.comum.Transacao;
import br.com.reserva.comum.log.Eventos;
import br.com.reserva.reserva.Reserva;
import br.com.reserva.reserva.ReservaDAO;
import br.com.reserva.sala.Sala;
import br.com.reserva.sala.SalaDAO;
import br.com.reserva.usuario.Usuario;

/*
 * RN14: bloqueio administrativo. A prévia só lê; a confirmação trava a sala,
 * cancela as reservas CONFIRMADA do período (as presentes NO MOMENTO da
 * confirmação), grava o bloqueio e, só depois do commit, notifica os donos.
 */
public class BloqueioService {

	private static final Logger LOG = Logger.getLogger(BloqueioService.class.getName());
	private static final String SALA_NAO_EXISTE = "A sala não existe.";

	private final Clock clock;

	private final SalaDAO salaDAO = new SalaDAO();
	private final ReservaDAO reservaDAO = new ReservaDAO();

	public BloqueioService(Clock clock) {
		this.clock = clock;
	}

	/** Prévia com as mesmas validações da confirmação: o erro aparece antes, não só ao confirmar. */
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

	/** Converte o pedido no fuso da sala e confirma o bloqueio. */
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

			// Entidades gerenciadas por esta sessão: o dirty checking grava o CANCELADA no commit.
			// Usa Reserva.cancelar() (só a transição da RN08): CONFIRMADA já iniciada também é cancelada.
			List<Reserva> canceladas = reservaDAO.buscarConfirmadasNoPeriodo(session, salaId, inicio, fim);
			canceladas.forEach(Reserva::cancelar);

			session.persist(new Bloqueio(inicio, fim, motivo, sala));
			return canceladas;
		});
		// Só depois do commit: nunca registra nem notifica o que não foi gravado.
		Eventos.registrar("Sala " + salaId + " bloqueada de " + inicio + " a " + fim + ": " + afetadas.size()
				+ " reserva(s) cancelada(s), administrador " + usuario.getId() + ". Motivo: " + motivo);
		notificarDonos(afetadas, motivo);
		return afetadas;
	}

	/** Regras do pedido de bloqueio, na ordem: permissão → período → passado → motivo. */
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
