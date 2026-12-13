package br.com.reserva.usuario;

import java.util.List;

import org.hibernate.Session;

public class UsuarioDAO {

	public Usuario buscarPorId(Session session, Long id) {
		return session.find(Usuario.class, id);
	}

	public List<Usuario> listarTodos(Session session) {
		return session.createQuery("SELECT u FROM Usuario u ORDER BY u.nome", Usuario.class).list();
	}
}
