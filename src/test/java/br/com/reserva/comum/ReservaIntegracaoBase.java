package br.com.reserva.comum;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.EnumSet;

import org.hibernate.Session;
import org.junit.jupiter.api.BeforeEach;

import br.com.reserva.bloqueio.Bloqueio;
import br.com.reserva.bloqueio.BloqueioService;
import br.com.reserva.recurso.Recurso;
import br.com.reserva.reserva.Reserva;
import br.com.reserva.reserva.ReservaService;
import br.com.reserva.reserva.enums.StatusReserva;
import br.com.reserva.sala.Sala;
import br.com.reserva.usuario.Usuario;
import br.com.reserva.usuario.enums.Perfil;

public abstract class ReservaIntegracaoBase extends IntegracaoMySqlTest {

	protected static final ZoneId SP = ZoneId.of("America/Sao_Paulo");

	protected final Clock clock = Clock.fixed(Instant.parse("2026-12-07T12:00:00Z"), ZoneOffset.UTC);
	protected final ReservaService service = new ReservaService(clock);
	protected final BloqueioService bloqueioService = new BloqueioService(clock);

	protected Sala sala;
	protected Usuario usuario;

	@BeforeEach
	protected void prepararBanco() {
		limparBanco();

		sala = new Sala("Sala Integração", 10, SP, LocalTime.of(7, 0), LocalTime.of(22, 0));
		for (DayOfWeek dia : EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY)) {
			sala.addDiaFuncionamento(dia);
		}

		usuario = new Usuario("Lucas Lisboa", Perfil.COLABORADOR);

		try (Session session = sessionFactory().openSession()) {
			session.beginTransaction();
			session.persist(sala);
			session.persist(usuario);
			session.getTransaction().commit();
		}
	}

	protected Reserva reserva(String inicioLocal, String fimLocal) {
		return new Reserva("Reunião", horario(inicioLocal), horario(fimLocal), 5, StatusReserva.CONFIRMADA, null,
				sala, usuario, null);
	}

	protected Instant horario(String local) {
		return LocalDateTime.parse(local).atZone(SP).toInstant();
	}

	protected Reserva gravar(Reserva reserva) {
		persistir(reserva);
		return reserva;
	}

	protected Usuario gravarUsuario(String nome, Perfil perfil) {
		Usuario u = new Usuario(nome, perfil);
		persistir(u);
		return u;
	}

	protected Sala gravarSala(String nome) {
		return gravarSala(nome, 10);
	}

	protected Sala gravarSala(String nome, int capacidade, Recurso... recursos) {
		Sala s = new Sala(nome, capacidade, SP, LocalTime.of(7, 0), LocalTime.of(20, 0));
		for (DayOfWeek dia : EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY)) {
			s.addDiaFuncionamento(dia);
		}
		for (Recurso recurso : recursos) {
			s.addRecurso(recurso);
		}
		persistir(s);
		return s;
	}

	protected Recurso gravarRecurso(String nome) {
		Recurso r = new Recurso(nome);
		persistir(r);
		return r;
	}

	protected Bloqueio gravarBloqueio(Sala s, String inicioLocal, String fimLocal) {
		Bloqueio b = new Bloqueio(horario(inicioLocal), horario(fimLocal), "Manutenção", s);
		persistir(b);
		return b;
	}

	private void persistir(Object entidade) {
		try (Session session = sessionFactory().openSession()) {
			session.beginTransaction();
			session.persist(entidade);
			session.getTransaction().commit();
		}
	}

	protected long contarReservas() {
		try (Session session = sessionFactory().openSession()) {
			return session.createQuery("select count(r) from Reserva r", Long.class).getSingleResult();
		}
	}

	protected long contarBloqueios() {
		try (Session session = sessionFactory().openSession()) {
			return session.createQuery("select count(b) from Bloqueio b", Long.class).getSingleResult();
		}
	}

	protected StatusReserva statusNoBanco(Long reservaId) {
		return reservaNoBanco(reservaId).getStatus();
	}

	protected Reserva reservaNoBanco(Long id) {
		try (Session session = sessionFactory().openSession()) {
			return session.find(Reserva.class, id);
		}
	}

	protected Long salaIdNoBanco(Long reservaId) {
		try (Session session = sessionFactory().openSession()) {
			return session.createQuery("select r.sala.id from Reserva r where r.id = :id", Long.class)
					.setParameter("id", reservaId).getSingleResult();
		}
	}

	protected void assertReservaInalterada(Reserva original) {
		Reserva noBanco = reservaNoBanco(original.getId());
		assertEquals(original.getTitulo(), noBanco.getTitulo());
		assertEquals(original.getInicioUtc(), noBanco.getInicioUtc());
		assertEquals(original.getFimUtc(), noBanco.getFimUtc());
		assertEquals(original.getStatus(), noBanco.getStatus());
		assertEquals(original.getSala().getId(), salaIdNoBanco(original.getId()));
	}
}
