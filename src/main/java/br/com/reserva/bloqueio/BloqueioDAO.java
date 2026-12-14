package br.com.reserva.bloqueio;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.hibernate.Session;

public class BloqueioDAO {
	public Optional<Bloqueio> buscaPorId(Session session, Long id) {
		return Optional.ofNullable(session.find(Bloqueio.class, id));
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
}
