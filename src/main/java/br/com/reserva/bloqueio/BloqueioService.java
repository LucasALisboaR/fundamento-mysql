package br.com.reserva.bloqueio;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.logging.Logger;

import br.com.reserva.comum.AcessoNegadoException;
import br.com.reserva.comum.NaoEncontradoException;
import br.com.reserva.comum.RegraNegocioException;
import br.com.reserva.comum.Transacao;
import br.com.reserva.reserva.Reserva;
import br.com.reserva.reserva.ReservaDAO;
import br.com.reserva.reserva.StatusReserva;
import br.com.reserva.sala.Sala;
import br.com.reserva.sala.SalaDAO;
import br.com.reserva.usuario.Perfil;
import br.com.reserva.usuario.Usuario;

public class BloqueioService {

	private final Clock clock;

	private final SalaDAO salaDAO = new SalaDAO();
	private final ReservaDAO reservaDAO = new ReservaDAO();
	private static final Logger LOG = Logger.getLogger(BloqueioService.class.getName());

	public BloqueioService(Clock clock) {
		this.clock = clock;
	}

	public List<Reserva> listarReservasAfetadas(Long salaId, Instant inicio, Instant fim) {
		return Transacao.ler(session -> reservaDAO.buscarConfirmadasNoPeriodo(session, salaId, inicio, fim));
	}

	public List<Reserva> bloquear(Long salaId, Instant inicio, Instant fim, String motivo, Usuario usuario) {
		List<Reserva> afetadas = Transacao.executar(session -> {
			if (usuario.getPerfil() != Perfil.ADMINISTRADOR) {
				throw new AcessoNegadoException();
			}

			if (!fim.isAfter(inicio)) {
				throw new RegraNegocioException("O fim deve ser depois do inicio.");
			}

			if (inicio.isBefore(clock.instant())) {
				throw new RegraNegocioException("O início não pode estar no passado.");
			}

			if (motivo == null || motivo.isBlank()) {
				throw new RegraNegocioException("O motivo deve ser informado.");
			}

			Sala sala = salaDAO.buscaUmETravaSala(session, salaId)
					.orElseThrow(() -> new NaoEncontradoException("A sala não existe."));

			List<Reserva> canceladas = reservaDAO.buscarConfirmadasNoPeriodo(session, salaId, inicio, fim);
			for (Reserva reserva : canceladas) {
				if (!reserva.getStatus().podeIrPara(StatusReserva.CANCELADA)) {
					throw new RegraNegocioException("A reserva não pode ser cancelada.");
				}
				reserva.setStatus(StatusReserva.CANCELADA);
			}

			session.persist(new Bloqueio(inicio, fim, motivo, sala));
			return canceladas;
		});
		// Só depois do commit: nunca notifica um cancelamento que não foi gravado.
		notificarDonos(afetadas, motivo);
		return afetadas;
	}

	private void notificarDonos(List<Reserva> canceladas, String motivo) {
		for (Reserva reserva : canceladas) {
			LOG.info("Notificação para " + reserva.getUsuario().getNome() + ": a reserva '" + reserva.getTitulo()
					+ "' foi cancelada por bloqueio da sala (" + motivo + ").");
		}
	}

}
