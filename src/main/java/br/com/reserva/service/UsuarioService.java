package br.com.reserva.service;

import org.hibernate.Session;
import org.hibernate.Transaction;

import br.com.config.HibernateUtils;
import br.com.reserva.dao.UsuarioDAO;
import br.com.reserva.model.Perfil;
import br.com.reserva.model.Usuario;
public class UsuarioService {
	private UsuarioDAO usuarioDAO = new UsuarioDAO();

	public UsuarioService() {
	}

	public Usuario criar(String nome, Perfil perfil, Long id) {
		try (Session session = openSession()) {
			Transaction tx = session.beginTransaction();
			try {
				Usuario usuarioAdmUsuario = usuarioDAO.buscarPorId(session, id);
				if (!usuarioAdmUsuario.getPerfil().equals(Perfil.ADMINISTRADOR)) {
					throw new RegraNegocioException("Opearção não permitida");
				}

				if (nome == null || nome.isBlank()) {
					throw new RegraNegocioException("O nome do usuário não pode ser vazio");
				}

				if (!perfil.equals(Perfil.COLABORADOR) && !perfil.equals(Perfil.ADMINISTRADOR)) {
					throw new RegraNegocioException("O perfil do usuário é inválido");
				}

				Usuario usuario = new Usuario(nome, perfil);

				session.persist(usuario);

				tx.commit();
				return null;
			} catch (RuntimeException e) {
				tx.rollback();
				throw e;
			}
		}
	}
	
	public Usuario editarPerfil(Perfil perfil, Long idUsuario, Usuario usuarioLogado) {
		try (Session session = openSession()) {
			Transaction tx = session.beginTransaction();
			try {
				if (!usuarioLogado.getPerfil().equals(Perfil.ADMINISTRADOR)) {
					throw new RegraNegocioException("Opearção não permitida.");
				}

				if (!perfil.equals(Perfil.COLABORADOR) && !perfil.equals(Perfil.ADMINISTRADOR)) {
					throw new RegraNegocioException("O perfil do usuário é inválido");
				}
				
				Usuario usuario = usuarioDAO.buscarPorId(session, idUsuario);
				if(usuario == null) {
					throw new RegraNegocioException("Usuário não encontrado.");
				}
				
				usuario.setPerfil(perfil);
				
				tx.commit();
				return null;
			} catch (RuntimeException e) {
				tx.rollback();
				throw e;
			}
		}
	}
	
	public Usuario editarNome(String nome, Long id) {
		try (Session session = openSession()) {
			Transaction tx = session.beginTransaction();
			try {
				Usuario usuario = usuarioDAO.buscarPorId(session, id);
				if (usuario == null) {
					throw new RegraNegocioException("Usuário não encontrado");
				}

				if (nome == null || nome.isBlank()) {
					throw new RegraNegocioException("O nome deve ser informado.");
				}
				
				usuario.setNome(nome);

				tx.commit();
				return null;
			} catch (RuntimeException e) {
				tx.rollback();
				throw e;
			}
		}
	}

	private Session openSession() {
		Session session = HibernateUtils.getSessionFactory().openSession();
		return session;
	}
}
