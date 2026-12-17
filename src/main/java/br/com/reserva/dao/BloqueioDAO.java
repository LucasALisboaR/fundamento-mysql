package br.com.reserva.dao;

import java.time.Instant;
import java.util.List;

import org.hibernate.Session;

import br.com.reserva.model.Bloqueio;

public class BloqueioDAO {
	
	public Bloqueio buscaUm(Long id, Session session) {
		return session.find(Bloqueio.class, id);
	}
	
	public boolean existeBloqueio(Session session, Long salaId, Instant inicio, Instant fim) {
		String hql = "SELECT COUNT(b) FROM Bloqueio b " + "WHERE b.sala.id = :salaId " + "AND b.inicioUtc < :fim "
				+ "AND b.fimUtc > :inicio ";

		var query = session.createQuery(hql, Long.class).setParameter("salaId", salaId).setParameter("inicio", inicio)
				.setParameter("fim", fim);

		Long total = query.getSingleResult();

		return total > 0;
	}

	public List<Bloqueio> buscarNoPeriodo(Session session, Long salaId, Instant inicio, Instant fim) {
		return session
				.createQuery("SELECT b FROM Bloqueio b WHERE b.sala.id = :salaId AND b.inicioUtc < :fim "
						+ "AND b.fimUtc > :inicio ORDER BY b.inicioUtc", Bloqueio.class)
				.setParameter("salaId", salaId).setParameter("inicio", inicio).setParameter("fim", fim).list();
	}

	public List<Bloqueio> buscarBloqueios(Session session, Instant agora) {
		return session
				.createQuery("FROM Bloqueio b "+ "JOIN FETCH b.sala " +"WHERE b.fimUtc > :agora ORDER BY b.inicioUtc", Bloqueio.class)
				.setParameter("agora", agora).list();
	}
}
