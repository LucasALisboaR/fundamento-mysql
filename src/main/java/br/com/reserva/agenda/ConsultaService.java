package br.com.reserva.agenda;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import org.hibernate.Session;

import br.com.reserva.bloqueio.Bloqueio;
import br.com.reserva.bloqueio.BloqueioDAO;
import br.com.reserva.comum.HibernateUtils;
import br.com.reserva.recurso.Recurso;
import br.com.reserva.recurso.RecursoDAO;
import br.com.reserva.reserva.Reserva;
import br.com.reserva.reserva.ReservaDAO;
import br.com.reserva.sala.Sala;
import br.com.reserva.sala.SalaDAO;
import br.com.reserva.usuario.Usuario;
import br.com.reserva.usuario.UsuarioDAO;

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
			return salaDAO.listarTodas(session);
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
