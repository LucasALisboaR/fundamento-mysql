package br.com.reserva.dao;

import java.util.List;
import java.util.Set;

import org.hibernate.Session;

import br.com.reserva.model.Recurso;

public class RecursoDAO {

	public List<Recurso> listarTodos(Session session) {
		return session.createQuery("SELECT r FROM Recurso r ORDER BY r.nome", Recurso.class).list();

	}

	public Recurso buscarPorId(Session session, Long id) {
		return session.find(Recurso.class, id);
	}

	public List<Recurso> buscarPorIds(Session session, Set<Long> ids) {
		if (ids.isEmpty()) {
			return List.of();
		}
		return session.createQuery("FROM Recurso r WHERE r.id IN (:ids) ORDER BY r.nome", Recurso.class)
				.setParameterList("ids", ids).list();
	}

	public boolean existeComNome(Session session, String nome, Long ignorarId) {
		if (ignorarId == null) {
			return session.createQuery("SELECT COUNT(r) FROM Recurso r WHERE r.nome = :nome", Long.class)
					.setParameter("nome", nome).getSingleResult() > 0;
		}
		String hql = "SELECT COUNT(r) FROM Recurso r WHERE r.nome = :nome AND r.id <> :id";
		var query = session.createQuery(hql, Long.class).setParameter("nome", nome).setParameter("id", ignorarId);

		Long total = query.getSingleResult();
		return total > 0;
	}

	public boolean buscaSeRecursoEstaEmUso(Session session, Long id) {
		String hql = "SELECT COUNT(s) FROM Sala s JOIN s.recursos r WHERE r.id = :id";
		var query = session.createQuery(hql, Long.class).setParameter("id", id);

		Long total = query.getSingleResult();
		return total > 0;
	}
	
	public List<Long> listarEmUso(Session session) {
        String hql = "SELECT DISTINCT r.id FROM Sala s JOIN s.recursos r";
        var query = session.createQuery(hql, Long.class).list();
        return query;
	}

}
