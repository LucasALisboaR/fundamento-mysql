package br.com.reserva.dao;

import java.util.List;
import java.util.Set;

import org.hibernate.Session;

import br.com.reserva.model.Recurso;

public class RecursoDAO {

	public List<Recurso> listarTodos(Session session) {
		return session.createQuery("SELECT r FROM Recurso r ORDER BY r.nome", Recurso.class).list();

	}

	public List<Recurso> buscarPorId(Session session, Set<Long> ids) {
		if (ids.isEmpty()) {
			return List.of();
		}
		return session.createQuery("FROM Recurso r WHERE r.id IN (:ids) ORDER BY r.nome", Recurso.class)
				.setParameterList("ids", ids).list();
	}
}
