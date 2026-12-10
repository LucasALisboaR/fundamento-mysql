package br.com.reserva.dao;

import java.util.List;

import org.hibernate.Session;

import br.com.reserva.model.Usuario;

public class UsuarioDAO {

	public Usuario buscarPorId(Session session, Long id) {
		return session.find(Usuario.class, id);
	}

	public List<Usuario> listarTodos(Session session) {
		return session.createQuery("SELECT u FROM Usuario u ORDER BY u.nome", Usuario.class).list();
	}
}
