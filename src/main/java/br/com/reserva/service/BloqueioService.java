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
				if (!usuario.usuarioAdministrador()) {
					throw new RegraNegocioException("Esta operação não é permitida.");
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

				Sala sala = salaDAO.buscaUmETravaSala(session, salaId);
				if (sala == null) {
				    throw new RegraNegocioException("A sala não existe.");
				}
				List<Reserva> afetadas = reservaDAO.buscarConfirmadasNoPeriodo(session, salaId, inicio, fim);
				for (Reserva reserva : afetadas) {
				    if (!reserva.getStatus().podeIrPara(StatusReserva.CANCELADA)) {
				        throw new RegraNegocioException("A reserva não pode ser cancelada.");
				    }
				    reserva.setStatus(StatusReserva.CANCELADA);
				}
				
				session.persist(new Bloqueio(inicio, fim, motivo, sala));
				tx.commit();
				notificarDonos(afetadas, motivo);
				return afetadas;
			} catch (RuntimeException e) {
				if (tx.isActive()) {
					tx.rollback();
				}
				throw e;
			}
		}
	}

	public List<Bloqueio> listarBloqueios(Usuario usuario){
		if (!usuario.usuarioAdministrador()) {
			throw new RegraNegocioException("Esta operação não é permitida.");
		}
		
		try (Session session = openSession()) {
			Instant agora = clock.instant();
			return bloqueioDAO.buscarBloqueios(session, agora);
		}
	}
	
	public void excluir(Long bloqueioId, Usuario usuarioLogado) {
		if(!usuarioLogado.usuarioAdministrador()) {
			throw new RegraNegocioException("Esta operação não é permitida.");
		}
		
		try(Session session = openSession()){
			Transaction tx = session.beginTransaction();
			try {
				Bloqueio bloqueio =  bloqueioDAO.buscaUm(bloqueioId, session);
				if(bloqueio == null){
					throw new RegraNegocioException("Bloqueio não encontrado");
				}
				
				session.delete(bloqueio);
				tx.commit();
			} catch (Exception e) {
				if (tx.isActive()) {
					tx.rollback();
				}
				throw e;
			}
		}
	}
	
	private void notificarDonos(List<Reserva> canceladas, String motivo) {
		for (Reserva reserva : canceladas) {
			LOG.info("Notificação para " + reserva.getUsuario().getNome() + ": a reserva '" + reserva.getTitulo()
					+ "' foi cancelada por bloqueio da sala (" + motivo + ").");
		}
	}

	private Session openSession() {
		Session session = HibernateUtils.getSessionFactory().openSession();
		return session;
	}
	
	

}
