package br.com.reserva.service;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import org.hibernate.Session;

import br.com.config.HibernateUtils;
import br.com.reserva.dao.BloqueioDAO;
import br.com.reserva.dao.RecursoDAO;
import br.com.reserva.dao.ReservaDAO;
import br.com.reserva.dao.SalaDAO;
import br.com.reserva.dao.UsuarioDAO;
import br.com.reserva.model.Bloqueio;
import br.com.reserva.model.Recurso;
import br.com.reserva.model.Reserva;
import br.com.reserva.model.Sala;
import br.com.reserva.model.Usuario;

public class ConsultaService {

	private final UsuarioDAO usuarioDAO = new UsuarioDAO();
	private final SalaDAO salaDAO = new SalaDAO();
	private final ReservaDAO reservaDAO = new ReservaDAO();
	private final BloqueioDAO bloqueioDAO = new BloqueioDAO();
	private final RecursoDAO recursoDAO = new RecursoDAO();
	
	public List<Usuario> listarUsuarios() {
		try (Session session = openSession()) {
			return usuarioDAO.listarTodos(session);
		}
	}

	public Usuario buscarUsuario(Long id) {
		try (Session session = openSession()) {
			return usuarioDAO.buscarPorId(session, id);
		}
	}

	public List<Sala> listarSalas() {
		try (Session session = openSession()) {
			return salaDAO.listarTodasAtivas(session);
		}
	}
	
	public List<Recurso> listarRecursos() {
		try (Session session = openSession()) {
			return recursoDAO.listarTodos(session);
		}
	}

	public Sala buscarSala(Long id) {
		try (Session session = openSession()) {
			return salaDAO.buscarPorId(session, id);
		}
	}

	public List<Reserva> listarReservasDoDia(Sala sala, LocalDate dia) {
		try (Session session = openSession()) {
			return reservaDAO.buscarDaSalaNoPeriodo(session, sala.getId(), inicioDoDia(sala, dia),
					inicioDoDia(sala, dia.plusDays(1)));
		}
	}

	public List<Bloqueio> listarBloqueiosDoDia(Sala sala, LocalDate dia) {
		try (Session session = openSession()) {
			return bloqueioDAO.buscarNoPeriodo(session, sala.getId(), inicioDoDia(sala, dia),
					inicioDoDia(sala, dia.plusDays(1)));
		}
	}

	private Instant inicioDoDia(Sala sala, LocalDate dia) {
		return dia.atStartOfDay(sala.getFuso()).toInstant();
	}

	private Session openSession() {
		return HibernateUtils.getSessionFactory().openSession();
	}
	
	public List<Reserva> listarProximasDoUsuario(Usuario usuario, Instant agora){
		try (Session session = openSession()) {
			return reservaDAO.buscarProximasDoUsuario(session, usuario.getId(), agora);
		}
	}
}
