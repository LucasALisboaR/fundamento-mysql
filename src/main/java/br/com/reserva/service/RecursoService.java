package br.com.reserva.service;

import java.util.List;

import org.hibernate.Session;
import org.hibernate.Transaction;

import br.com.config.HibernateUtils;
import br.com.reserva.dao.RecursoDAO;
import br.com.reserva.model.Perfil;
import br.com.reserva.model.Recurso;
import br.com.reserva.model.Usuario;

public class RecursoService {

	private final RecursoDAO recursoDao = new RecursoDAO();

	public Recurso criar(String nome, Usuario usuario) {
		try (Session session = openSession()) {
			Transaction tx = session.beginTransaction();
			try {
				validaRecurso(usuario, nome);

				boolean nomeJaExiste = recursoDao.existeComNome(session, nome.trim(), null);
				if (nomeJaExiste) {
					throw new RegraNegocioException("Já existe um recurso com nome informado.");
				}

				Recurso recurso = new Recurso(nome.trim());

				session.persist(recurso);

				tx.commit();
				return recurso;
			} catch (RuntimeException e) {
				if (tx.isActive()) {
					tx.rollback();
				}
				throw e;
			}
		}
	}
	
	public List<Recurso> listar(){
		try(Session session = openSession()){
			return recursoDao.listarTodos(session);
		}
	}
	
	public List<Long> listarEmUso(){
		try(Session session = openSession()){
			return recursoDao.listarEmUso(session);
		}
	}

	public Recurso alterar(Long recursoId, String nome, Usuario usuario) {
		try (Session session = openSession()) {
			Transaction tx = session.beginTransaction();
			try {

				validaRecurso(usuario, nome);
				Recurso recurso = recursoDao.buscarPorId(session, recursoId);
				if (recurso == null) {
					throw new RegraNegocioException("Recurso não encontrado.");
				}

				boolean nomeJaExiste = recursoDao.existeComNome(session, nome.trim(), recursoId);
				if (nomeJaExiste) {
					throw new RegraNegocioException("Já existe um recurso com nome informado.");
				}

				recurso.setNome(nome.trim());

				tx.commit();
				return recurso;
			} catch (RuntimeException e) {
				if (tx.isActive()) {
					tx.rollback();
				}
				throw e;
			}
		}
	}

	public void excluir(Long recursoId, Usuario usuario) {
		try (Session session = openSession()) {
			Transaction tx = session.beginTransaction();
			try {
				boolean isAdm = usuario.getPerfil().equals(Perfil.ADMINISTRADOR);
				if (!isAdm) {
					throw new RegraNegocioException("Esta operação não é permitida.");
				}

				Recurso recurso = recursoDao.buscarPorId(session, recursoId);
				if (recurso == null) {
					throw new RegraNegocioException("Recurso não encontrado.");
				}

				boolean recursoEmUso = recursoDao.buscaSeRecursoEstaEmUso(session, recursoId);
				if (recursoEmUso) {
					throw new RegraNegocioException("O recurso está em uso e não pode ser excluído.");
				}

				session.delete(recurso);

				tx.commit();
			} catch (RuntimeException e) {
				if (tx.isActive()) {
					tx.rollback();
				}
				throw e;
			}
		}
	}

	private void validaRecurso(Usuario usuario, String nome) {
		boolean isAdm = usuario.getPerfil().equals(Perfil.ADMINISTRADOR);
		if (!isAdm) {
			throw new RegraNegocioException("Esta operação não é permitida.");
		}

		if (nome == null || nome.isBlank()) {
			throw new RegraNegocioException("O nome do recurso não pode ser vazio.");
		}

	}

	private Session openSession() {
		return HibernateUtils.getSessionFactory().openSession();
	}
}
