package br.com.reserva.dao;

import java.time.Instant;

import org.hibernate.Session;


public class BloqueioDAO {
	public boolean existeBloqueio(Session session, Long salaId, Instant inicio, Instant fim) {
		String hql = "SELECT COUNT(b) FROM Bloqueio b " + "WHERE b.sala.id = :salaId " + "AND b.inicioUtc < :fim "
				+ "AND b.fimUtc > :inicio ";


		var query = session.createQuery(hql, Long.class)
				.setParameter("salaId", salaId)
				.setParameter("inicio", inicio)
				.setParameter("fim", fim);

		Long total = query.getSingleResult();

		return total > 0;
	}
}
