package br.com.reserva.agenda;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import br.com.reserva.bloqueio.Bloqueio;
import br.com.reserva.bloqueio.BloqueioDAO;
import br.com.reserva.comum.Transacao;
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
		return Transacao.ler(session -> usuarioDAO.listarTodos(session));
	}

	public Usuario buscarUsuario(Long id) {
		return Transacao.ler(session -> usuarioDAO.buscarPorId(session, id).orElse(null));
	}

	public List<Sala> listarSalas() {
		return Transacao.ler(session -> salaDAO.listarTodas(session));
	}
	
	public List<Recurso> listarRecursos() {
		return Transacao.ler(session -> recursoDAO.listarTodos(session));
	}

	public Sala buscarSala(Long id) {
		return Transacao.ler(session -> salaDAO.buscarPorId(session, id).orElse(null));
	}

	public List<Reserva> listarReservasDoDia(Sala sala, LocalDate dia) {
		return Transacao.ler(session -> reservaDAO.buscarDaSalaNoPeriodo(session, sala.getId(), inicioDoDia(sala, dia),
					inicioDoDia(sala, dia.plusDays(1))));
	}

	public List<Bloqueio> listarBloqueiosDoDia(Sala sala, LocalDate dia) {
		return Transacao.ler(session -> bloqueioDAO.buscarNoPeriodo(session, sala.getId(), inicioDoDia(sala, dia),
					inicioDoDia(sala, dia.plusDays(1))));
	}

	private Instant inicioDoDia(Sala sala, LocalDate dia) {
		return dia.atStartOfDay(sala.getFuso()).toInstant();
	}

	
	public List<Reserva> listarProximasDoUsuario(Usuario usuario, Instant agora){
		return Transacao.ler(session -> reservaDAO.buscarProximasDoUsuario(session, usuario.getId(), agora));
	}
}
