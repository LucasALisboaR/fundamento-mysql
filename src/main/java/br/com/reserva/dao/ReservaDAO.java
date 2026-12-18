package br.com.reserva.dao;

import java.time.Instant;
import java.util.List;

import javax.persistence.LockModeType;

import org.hibernate.Session;
import org.hibernate.query.Query;

import br.com.reserva.model.Reserva;
import br.com.reserva.model.StatusReserva;

public class ReservaDAO {

	public Reserva buscarPorId(Session session, Long id) {
		return session.find(Reserva.class, id);
	}

	public List<Reserva> buscarTodas(Session session) {
		Query<Reserva> query = session.createQuery("from Reserva", Reserva.class);
		List<Reserva> resultList = query.list();

		return resultList;
	}

	public Reserva buscaUmETravaReserva(Session session, Long id) {
		// trava a linha da reserva. enquanto a transação estiver aberta, ngm pode mexer
		// na reserva
		return session.find(Reserva.class, id, LockModeType.PESSIMISTIC_WRITE);
	}

	public boolean existeConflito(Session session, Reserva reserva) {
		String hql = "SELECT COUNT(r) FROM Reserva r " + "WHERE r.sala.id = :salaId " + "AND r.inicioUtc < :fim "
				+ "AND r.fimUtc > :inicio " + "AND r.status not in (:ignorados)";

		if (reserva.getId() != null) {
			hql += " AND r.id != :id";
		}

		var query = session.createQuery(hql, Long.class).setParameter("salaId", reserva.getSala().getId())
				.setParameter("inicio", reserva.getInicioUtc()).setParameter("fim", reserva.getFimUtc())
				.setParameter("ignorados", List.of(StatusReserva.CANCELADA, StatusReserva.NAO_COMPARECEU));

		if (reserva.getId() != null) {
			query.setParameter("id", reserva.getId());
		}

		Long totalConflitos = query.getSingleResult();

		return totalConflitos > 0;
	}

	public int marcarNaoCompareceu(Session session, Instant limite) {
		return session
				.createQuery(
						"update Reserva r set r.status = :novo " + "where r.status = :atual and r.inicioUtc <= :limite")
				.setParameter("novo", StatusReserva.NAO_COMPARECEU).setParameter("atual", StatusReserva.CONFIRMADA)
				.setParameter("limite", limite).executeUpdate();
	}

	public int marcarConcluidas(Session session, Instant agora) {
		return session
				.createQuery(
						"update Reserva r set r.status = :novo " + "where r.status = :atual and r.fimUtc <= :agora")
				.setParameter("novo", StatusReserva.CONCLUIDA).setParameter("atual", StatusReserva.EM_USO)
				.setParameter("agora", agora).executeUpdate();
	}

	public List<Reserva> buscarConfirmadasNoPeriodo(Session session, Long salaId, Instant inicio, Instant fim) {
		Query<Reserva> query = session
				.createQuery("SELECT r FROM Reserva r " + "JOIN FETCH r.usuario " + "WHERE r.sala.id = :salaId "
						+ "AND r.status = :confirmada " + "AND r.inicioUtc < :fim " + "AND r.fimUtc > :inicio "
						+ "ORDER BY r.inicioUtc", Reserva.class)
				.setParameter("salaId", salaId).setParameter("confirmada", StatusReserva.CONFIRMADA)
				.setParameter("inicio", inicio).setParameter("fim", fim);
		List<Reserva> resultList = query.list();

		return resultList;
	}

	public List<Reserva> buscarDaSalaNoPeriodo(Session session, Long salaId, Instant inicio, Instant fim) {
		return session
				.createQuery("SELECT r FROM Reserva r JOIN FETCH r.usuario WHERE r.sala.id = :salaId "
						+ "AND r.inicioUtc < :fim AND r.fimUtc > :inicio ORDER BY r.inicioUtc", Reserva.class)
				.setParameter("salaId", salaId).setParameter("inicio", inicio).setParameter("fim", fim).list();
	}

	public List<Reserva> buscarFuturasConfirmadasDaSerieETrava(Session session, Long serieId, Instant aPartirDe,
			Instant agora) {
		Query<Reserva> query = session
				.createQuery("FROM Reserva r " + "WHERE r.serie.id = :serieId " + "AND r.status = :confirmada "
						+ "AND r.inicioUtc >= :aPartirDe " + "AND r.inicioUtc > :agora " + "ORDER BY r.inicioUtc",
						Reserva.class)
				.setParameter("serieId", serieId).setParameter("confirmada", StatusReserva.CONFIRMADA)
				.setParameter("aPartirDe", aPartirDe).setParameter("agora", agora)
				.setLockMode(LockModeType.PESSIMISTIC_WRITE);
		List<Reserva> resultList = query.list();

		return resultList;
	}

	public List<Object[]> contarPorStatusNoPeriodo(Session session, Long salaId, Instant inicio, Instant fim) {
		return session
				.createQuery(
						"SELECT r.status, COUNT(r) FROM Reserva r " + "WHERE r.sala.id = :salaId "
								+ "AND r.inicioUtc >= :inicio " + "AND r.inicioUtc < :fim " + "GROUP BY r.status",
						Object[].class)
				.setParameter("salaId", salaId).setParameter("inicio", inicio).setParameter("fim", fim).list();
	}

	public List<Reserva> buscarProximasDoUsuario(Session session, Long usuarioId, Instant agora) {
		Query<Reserva> query = session
				.createQuery(
						"SELECT r FROM Reserva r JOIN FETCH r.sala " + "WHERE r.usuario.id = :usuarioId "
								+ "AND r.fimUtc > :agora " + "AND r.status IN (:ativos) " + "ORDER BY r.inicioUtc",
						Reserva.class)
				.setParameter("usuarioId", usuarioId).setParameter("agora", agora)
				.setParameter("ativos", List.of(StatusReserva.CONFIRMADA, StatusReserva.EM_USO));
		List<Reserva> resultList = query.list();

		return resultList;
	}
	
	public boolean temReservasNaSala(Session session, Long salaId, Instant agora) {
		Query<Reserva> query = session
				.createQuery(
						"SELECT r FROM Reserva r JOIN FETCH r.sala " + "WHERE r.sala.id = :salaId "
								+ "AND r.fimUtc > :agora " + "AND r.status IN (:ativos) " + "ORDER BY r.inicioUtc",
						Reserva.class)
				.setParameter("salaId", salaId).setParameter("agora", agora)
				.setParameter("ativos", List.of(StatusReserva.CONFIRMADA, StatusReserva.EM_USO));
		List<Reserva> resultList = query.list();

		return resultList.size() > 0;
	}

}
