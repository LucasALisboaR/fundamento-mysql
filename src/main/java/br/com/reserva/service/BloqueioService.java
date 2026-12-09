package br.com.reserva.service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.logging.Logger;

import org.hibernate.Session;
import org.hibernate.Transaction;

import br.com.config.HibernateUtils;
import br.com.reserva.dao.BloqueioDAO;
import br.com.reserva.dao.ReservaDAO;
import br.com.reserva.dao.SalaDAO;
import br.com.reserva.model.Bloqueio;
import br.com.reserva.model.Perfil;
import br.com.reserva.model.Reserva;
import br.com.reserva.model.Sala;
import br.com.reserva.model.StatusReserva;
import br.com.reserva.model.Usuario;

public class BloqueioService {

	private final Clock clock;

	private final SalaDAO salaDAO = new SalaDAO();
	private final ReservaDAO reservaDAO = new ReservaDAO();
	private final BloqueioDAO bloqueioDAO = new BloqueioDAO();
	private static final Logger LOG = Logger.getLogger(BloqueioService.class.getName());

	public BloqueioService(Clock clock) {
		this.clock = clock;
	}

	public List<Reserva> listarReservasAfetadas(Long salaId, Instant inicio, Instant fim) {
		try (Session session = openSession()) {
			return reservaDAO.buscarConfirmadasNoPeriodo(session, salaId, inicio, fim);
		}
	}

	public List<Reserva> bloquear(Long salaId, Instant inicio, Instant fim, String motivo, Usuario usuario) {
		try (Session session = openSession()) {
			Transaction tx = session.beginTransaction();
			try {
				if(salaId == null) {
					throw new RegraNegocioException("A sla informada não existe.");
				}

				if (usuario.getPerfil() != Perfil.ADMINISTRADOR) {
					throw new RegraNegocioException("Essa ação não pode ser realizada.");
				}
				
				if (!fim.isAfter(inicio)) {
					throw new RegraNegocioException("O fim deve ser depois do inicio.");
				}

				if (inicio.isBefore(clock.instant())) {
					throw new RegraNegocioException("O Inicio não pode estar no passado.");
				}

				if (motivo == null || motivo.isBlank()) {
					throw new RegraNegocioException("O motivo deve ser informado.");
				}

				Sala sala = salaDAO.buscaUmETravaSala(session, salaId);
				List<Reserva> afetadas = reservaDAO.buscarConfirmadasNoPeriodo(session, salaId, inicio, fim);
				for (Reserva reserva : afetadas) {
				    if (!reserva.getStatus().podeIrPara(StatusReserva.CANCELADA)) {
				        throw new RegraNegocioException("A reserva não pode ser cancelada.");
				    }
				    reserva.setStatus(StatusReserva.CANCELADA);
				}
				
				session.persist(new Bloqueio(inicio, fim, motivo, sala));
				tx.commit();

				for (Reserva reserva : afetadas) {
				    LOG.info("Notificação para " + reserva.getUsuario().getNome() + ": a reserva '" + reserva.getTitulo()
				            + "' foi cancelada por bloqueio da sala (" + motivo + ").");
				}
				
				return afetadas;
			} catch (RuntimeException e) {
				tx.rollback();
				throw e;
			}
		}
	}

	private Session openSession() {
		Session session = HibernateUtils.getSessionFactory().openSession();
		return session;
	}

}
