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
import br.com.reserva.model.Reserva;
import br.com.reserva.model.Sala;
import br.com.reserva.model.StatusReserva;
import br.com.reserva.model.Usuario;

public class BloqueioService {

	private static final String NAO_PERMITIDA = "Operação não permitida.";

	private final Clock clock;
	private final SalaDAO salaDAO = new SalaDAO();
	private final ReservaDAO reservaDAO = new ReservaDAO();
	private final BloqueioDAO bloqueioDAO = new BloqueioDAO();

	private static final Logger LOG = Logger.getLogger(BloqueioService.class.getName());

	public BloqueioService(Clock clock) {
		this.clock = clock;
	}

	public List<Reserva> criar(Long salaId, Instant inicio, Instant fim, String motivo, Usuario usuario) {

		validaUsuario(usuario);

		validaCampos(inicio, fim, motivo);

		try (Session session = HibernateUtils.getSessionFactory().openSession()) {
			Transaction tx = session.beginTransaction();
			try {
				Sala sala = salaDAO.buscaUmETravaSala(session, salaId);
				if (sala == null) {
					throw new RegraNegocioException("A sala não existe.");
				}

				List<Reserva> afetadas = reservaDAO.buscarConfirmadasNoPeriodo(session, salaId, inicio, fim);
				for (Reserva reserva : afetadas) {
					boolean reservaPodeSerCancelada = reserva.getStatus().podeIrPara(StatusReserva.CANCELADA);
					if (!reservaPodeSerCancelada) {
						throw new RegraNegocioException("A reserva não pode ser cancelada.");
					}
					reserva.setStatus(StatusReserva.CANCELADA);
				}
				
				Bloqueio bloqueio = new Bloqueio(inicio, fim, motivo, sala);
				session.persist(bloqueio);
				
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

	public List<Reserva> listarReservasAfetadas(Long salaId, Instant inicio, Instant fim) {
		try (Session session = HibernateUtils.getSessionFactory().openSession()) {
			return reservaDAO.buscarConfirmadasNoPeriodo(session, salaId, inicio, fim);
		}
	}

	public List<Bloqueio> listarBloqueios(Usuario usuario) {
		validaUsuario(usuario);

		try (Session session = HibernateUtils.getSessionFactory().openSession()) {
			Instant agora = clock.instant();
			return bloqueioDAO.buscarBloqueios(session, agora);
		}
	}

	public void excluir(Long bloqueioId, Usuario usuario) {
		validaUsuario(usuario);

		try (Session session = HibernateUtils.getSessionFactory().openSession()) {
			Transaction tx = session.beginTransaction();
			try {
				Bloqueio bloqueio = bloqueioDAO.buscaUm(bloqueioId, session);
				if (bloqueio == null) {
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

	private void validaUsuario(Usuario usuarioLogado) {
		if (!usuarioLogado.usuarioAdministrador()) {
			throw new RegraNegocioException(NAO_PERMITIDA);
		}
	}

	private void validaCampos(Instant inicio, Instant fim, String motivo) {
		if (!fim.isAfter(inicio))
			throw new RegraNegocioException("O fim deve ser depois do inicio.");

		if (inicio.isBefore(clock.instant()))
			throw new RegraNegocioException("O início não pode estar no passado.");

		if (motivo == null || motivo.isBlank())
			throw new RegraNegocioException("O motivo deve ser informado.");
	}

	private void notificarDonos(List<Reserva> canceladas, String motivo) {
		for (Reserva reserva : canceladas) {
			LOG.info("Notificação para " + reserva.getUsuario().getNome() + ": a reserva '" + reserva.getTitulo()
					+ "' foi cancelada por bloqueio da sala (" + motivo + ").");
		}
	}

}
