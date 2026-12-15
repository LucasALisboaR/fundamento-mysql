package br.com.reserva.usuario;

import java.util.List;
import java.util.Optional;

import org.hibernate.Session;

public class UsuarioDAO {

	public Optional<Usuario> buscarPorId(Session session, Long id) {
		return Optional.ofNullable(session.find(Usuario.class, id));
	}

	public List<Usuario> listarTodosAtivos(Session session) {
		return session.createQuery("SELECT u FROM Usuario u WHERE u.ativo = :ativo ORDER BY u.nome", Usuario.class)
				.setParameter("ativo", true)
				.list();
	}
}
