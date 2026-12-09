package br.com.reserva.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.EnumSet;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.hibernate.Session;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import br.com.reserva.IntegracaoMySqlTest;
import br.com.reserva.model.Perfil;
import br.com.reserva.model.Reserva;
import br.com.reserva.model.Sala;
import br.com.reserva.model.StatusReserva;
import br.com.reserva.model.Usuario;

public class ReservaServiceIntegracaoTest extends IntegracaoMySqlTest {
	private static final ZoneId SP = ZoneId.of("America/Sao_Paulo");

	private final Clock clock = Clock.fixed(Instant.parse("2026-12-07T12:00:00Z"), ZoneOffset.UTC);
	private final ReservaService service = new ReservaService(clock);

	private Sala sala;
	private Usuario usuario;

	@BeforeEach
	void prepararBanco() {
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

	private Reserva reserva(String inicioLocal, String fimLocal) {
		Instant inicio = LocalDateTime.parse(inicioLocal).atZone(SP).toInstant();
		Instant fim = LocalDateTime.parse(fimLocal).atZone(SP).toInstant();

		return new Reserva("Reunião", inicio, fim, 5, StatusReserva.CONFIRMADA, null, sala, usuario, null);
	}

	private long contarReservas() {
		try (Session session = sessionFactory().openSession()) {
			return session.createQuery("select count(r) from Reserva r", Long.class).getSingleResult();
		}
	}
	
	private Reserva gravar(Reserva reserva) {
	    try (Session session = sessionFactory().openSession()) {
	        session.beginTransaction();
	        session.persist(reserva);
	        session.getTransaction().commit();
	    }
	    return reserva;
	}

	private Usuario gravarUsuario(String nome, Perfil perfil) {
	    Usuario u = new Usuario(nome, perfil);
	    try (Session session = sessionFactory().openSession()) {
	        session.beginTransaction();
	        session.persist(u);
	        session.getTransaction().commit();
	    }
	    return u;
	}

	private StatusReserva statusNoBanco(Long reservaId) {
	    try (Session session = sessionFactory().openSession()) {
	        return session.find(Reserva.class, reservaId).getStatus();
	    }
	}
	
	private Reserva reservaNoBanco(Long id) {
	    try (Session session = sessionFactory().openSession()) {
	        return session.find(Reserva.class, id);
	    }
	}

	@Test
	void reservasEncostadasNaoConflitamRN01() {
		Reserva r1 = reserva("2026-12-08T10:00", "2026-12-08T11:00");
		Reserva r2 = reserva("2026-12-08T11:00", "2026-12-08T12:00");

		service.reservar(r1);
		assertDoesNotThrow(() -> service.reservar(r2));

		assertEquals(2L, contarReservas());
	}

	@Test
	void reservasConflitamQuandoHorariosSobrepoemRN02() {
		Reserva r1 = reserva("2026-12-08T10:00", "2026-12-08T11:00");
		Reserva r2 = reserva("2026-12-08T09:30", "2026-12-08T10:30");

		service.reservar(r1);

		RegraNegocioException e = assertThrows(RegraNegocioException.class, () -> service.reservar(r2));
		assertEquals("Não foi possível reservar, houve um conflito.", e.getMessage());
		assertEquals(1L, contarReservas());
	}

	@Test
	void reservaCanceladaOuNCompareceuNaoBloqueiaHorarioRN10() {
		Reserva r1 = reserva("2026-12-08T10:00", "2026-12-08T11:00");
		r1.setStatus(StatusReserva.CANCELADA);
		
		gravar(r1);

		Reserva r2 = reserva("2026-12-08T10:00", "2026-12-08T11:00");

		assertDoesNotThrow(() -> service.reservar(r2));

		assertEquals(2L, contarReservas());
	}

	@Test
	void vinteThreadsNoMesmoHorarioSoUmaReservaEhCriada() throws Exception {
		int quantidade = 20;
		ExecutorService executor = Executors.newFixedThreadPool(quantidade);
		CountDownLatch largada = new CountDownLatch(1);

		AtomicInteger sucessos = new AtomicInteger();
		AtomicInteger conflitos = new AtomicInteger();
		AtomicInteger outrosErros = new AtomicInteger();

		for (int i = 0; i < quantidade; i++) {
			executor.submit(() -> {
				Reserva r = reserva("2026-12-08T10:00", "2026-12-08T11:00");
				try {
					largada.await();

					service.reservar(r);
					sucessos.incrementAndGet();

				} catch (RegraNegocioException e) {
					conflitos.incrementAndGet();
				} catch (Exception e) {
					e.printStackTrace();
					outrosErros.incrementAndGet();
				}
			});
		}

		largada.countDown();

		executor.shutdown();
		assertTrue(executor.awaitTermination(30, TimeUnit.SECONDS), "As threads não terminaram a tempo");

		assertEquals(1, sucessos.get());
		assertEquals(19, conflitos.get());
		assertEquals(0, outrosErros.get());
		assertEquals(1L, contarReservas());
	}
	
	//CANCELAR
	@Test
	void donoCancelaAPropriaReservaAntesDoInicio() {
	    Reserva r = gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));

	    service.cancelar(r.getId(), usuario);

	    assertEquals(StatusReserva.CANCELADA, statusNoBanco(r.getId()));
	}
	
	@Test
	void outroUsuarioAdmCancelaAReserva() {
	    Reserva r = gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));
	    Usuario u2 = gravarUsuario("Tester", Perfil.ADMINISTRADOR);

	    service.cancelar(r.getId(), u2);

	    assertEquals(StatusReserva.CANCELADA, statusNoBanco(r.getId()));
	}
	
	@Test
	void outroUsuarioNAdmTentaCancelarReserva() {
	    Reserva r = gravar(reserva("2026-12-08T11:00", "2026-12-08T12:00"));
	    Usuario u2 = gravarUsuario("Tester", Perfil.COLABORADOR);

		RegraNegocioException e = assertThrows(RegraNegocioException.class, () -> service.cancelar(r.getId(), u2));
		assertEquals("Esta operação não é permitida.", e.getMessage());
		assertEquals(StatusReserva.CONFIRMADA, statusNoBanco(r.getId()));
	}
	
	@Test
	void donoTentaCancelarAPropriaReservaDepoisDoInicio() {
	    Reserva r = gravar(reserva("2026-12-07T08:00", "2026-12-07T09:00"));

		RegraNegocioException e = assertThrows(RegraNegocioException.class, () -> service.cancelar(r.getId(), usuario));
		assertEquals("Essa reserva não pode ser cancelada aṕos o início.", e.getMessage());
	}
	
	@Test
	void nCancelaExatamenteNoInicio() {
	    Reserva r = gravar(reserva("2026-12-07T09:00", "2026-12-07T10:00"));

	    RegraNegocioException e = assertThrows(RegraNegocioException.class, () -> service.cancelar(r.getId(), usuario));
		assertEquals("Essa reserva não pode ser cancelada aṕos o início.", e.getMessage());
	}
	
	@Test
	void nCancelaDuasVezes() {
	    Reserva r = gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));
	    
	    service.cancelar(r.getId(), usuario);

	    RegraNegocioException e = assertThrows(RegraNegocioException.class, () -> service.cancelar(r.getId(), usuario));
		assertEquals("A reserva não pode ser cancelada.", e.getMessage());
	}
	
	@Test
	void reservaNExiste() {	    
	    RegraNegocioException e = assertThrows(RegraNegocioException.class, () -> service.cancelar(999999L, usuario));
		assertEquals("A reserva não existe.", e.getMessage());
	}
	
	//CHECKIN
	@Test
	void donoFazCheckinNaPropriaReservaExato() {
	    Reserva r = gravar(reserva("2026-12-07T09:00", "2026-12-07T10:00"));
	    service.fazerCheckin(r.getId(), usuario);

	    assertEquals(StatusReserva.EM_USO, statusNoBanco(r.getId()));
	}
	
	@Test
	void checkIn14MinDepois() {
	    Reserva r = gravar(reserva("2026-12-07T08:46", "2026-12-07T09:46"));
	    service.fazerCheckin(r.getId(), usuario);

	    assertEquals(StatusReserva.EM_USO, statusNoBanco(r.getId()));
	}
	
	@Test
	void checkIn15MinDepois() {
	    Reserva r = gravar(reserva("2026-12-07T08:45", "2026-12-07T09:45"));
	    service.fazerCheckin(r.getId(), usuario);

	    assertEquals(StatusReserva.EM_USO, statusNoBanco(r.getId()));
	}
	
	@Test
	void naoFazCheckin16MinDepois() {
	    Reserva r = gravar(reserva("2026-12-07T08:44", "2026-12-07T09:44"));
	    RegraNegocioException e = assertThrows(RegraNegocioException.class, () -> 
	    service.fazerCheckin(r.getId(), usuario));
	    
		assertEquals("O check-in só é permitido do início até 15 minutos depois.", e.getMessage());
	    assertEquals(StatusReserva.CONFIRMADA, statusNoBanco(r.getId()));	}
	
	@Test
	void tentaCheckinAntesDoInicio() {
	    Reserva r = gravar(reserva("2026-12-07T09:15", "2026-12-07T10:15"));
	    RegraNegocioException e = assertThrows(RegraNegocioException.class, () -> 
	    service.fazerCheckin(r.getId(), usuario));
	    
		assertEquals("O check-in só é permitido do início até 15 minutos depois.", e.getMessage());
	    assertEquals(StatusReserva.CONFIRMADA, statusNoBanco(r.getId()));
	}

	@Test
	void outroUsuarioTentaCheckin() {
	    Reserva r = gravar(reserva("2026-12-07T09:00", "2026-12-07T10:00"));
	    Usuario u2 = gravarUsuario("Tester", Perfil.ADMINISTRADOR);
	    RegraNegocioException e = assertThrows(RegraNegocioException.class, () -> 
	    service.fazerCheckin(r.getId(), u2));
	    
		assertEquals("Esta operação não é permitida.", e.getMessage());
	    assertEquals(StatusReserva.CONFIRMADA, statusNoBanco(r.getId()));
	}
	
	@Test
	void naoFazCheckinEmReservaCancelada() {
		Reserva r = reserva("2026-12-07T09:00", "2026-12-07T10:00");
		r.setStatus(StatusReserva.CANCELADA);
	    gravar(r);
	    
	    RegraNegocioException e = assertThrows(RegraNegocioException.class, () -> 
	    service.fazerCheckin(r.getId(), usuario));
	    
		assertEquals("A reserva não pode ser considerada em uso.", e.getMessage());
	    assertEquals(StatusReserva.CANCELADA, statusNoBanco(r.getId()));
	}
	
	@Test
	void verificaOcheckInEM() {
	    Reserva r = gravar(reserva("2026-12-07T08:45", "2026-12-07T09:45"));
	    service.fazerCheckin(r.getId(), usuario);

	    assertEquals(Instant.parse("2026-12-07T12:00:00Z"), reservaNoBanco(r.getId()).getCheckinEm());
	    assertEquals(StatusReserva.EM_USO, statusNoBanco(r.getId()));
	}

	//EDITAR
	private Instant horario(String local) {
		return LocalDateTime.parse(local).atZone(SP).toInstant();
	}

	private Sala gravarSala(String nome) {
		Sala s = new Sala(nome, 10, SP, LocalTime.of(7, 0), LocalTime.of(20, 0));
		for (DayOfWeek dia : EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY)) {
			s.addDiaFuncionamento(dia);
		}
		try (Session session = sessionFactory().openSession()) {
			session.beginTransaction();
			session.persist(s);
			session.getTransaction().commit();
		}
		return s;
	}

	private Long salaIdNoBanco(Long reservaId) {
		try (Session session = sessionFactory().openSession()) {
			return session.createQuery("select r.sala.id from Reserva r where r.id = :id", Long.class)
					.setParameter("id", reservaId).getSingleResult();
		}
	}

	private void assertReservaInalterada(Reserva original) {
		Reserva noBanco = reservaNoBanco(original.getId());
		assertEquals(original.getTitulo(), noBanco.getTitulo());
		assertEquals(original.getInicioUtc(), noBanco.getInicioUtc());
		assertEquals(original.getFimUtc(), noBanco.getFimUtc());
		assertEquals(original.getStatus(), noBanco.getStatus());
		assertEquals(original.getSala().getId(), salaIdNoBanco(original.getId()));
	}

	@Test
	void donoEditaHorarioNaMesmaSala() {
		Reserva r = gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));

		service.editar(r.getId(), sala.getId(), null,
				horario("2026-12-08T14:00"), horario("2026-12-08T15:00"), usuario);

		Reserva noBanco = reservaNoBanco(r.getId());
		assertEquals(horario("2026-12-08T14:00"), noBanco.getInicioUtc());
		assertEquals(horario("2026-12-08T15:00"), noBanco.getFimUtc());
		assertEquals(StatusReserva.CONFIRMADA, noBanco.getStatus());
		assertNull(noBanco.getCheckinEm());
	}

	@Test
	void donoEditaSoOTitulo() {
		Reserva r = gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));

		service.editar(r.getId(), sala.getId(), "Planejamento", null, null, usuario);

		Reserva noBanco = reservaNoBanco(r.getId());
		assertEquals("Planejamento", noBanco.getTitulo());
		assertEquals(r.getInicioUtc(), noBanco.getInicioUtc());
		assertEquals(r.getFimUtc(), noBanco.getFimUtc());
	}

	@Test
	void tituloEmBrancoNaoAlteraOTitulo() {
		Reserva r = gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));

		service.editar(r.getId(), sala.getId(), "   ", null, null, usuario);

		assertEquals("Reunião", reservaNoBanco(r.getId()).getTitulo());
	}

	@Test
	void donoMudaParaOutraSalaLivre() {
		Reserva r = gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));
		Sala salaB = gravarSala("Sala B");

		service.editar(r.getId(), salaB.getId(), null, null, null, usuario);

		assertEquals(salaB.getId(), salaIdNoBanco(r.getId()));
	}

	@Test
	void naoMudaParaOutraSalaOcupadaNoHorario() {
		Reserva r = gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));
		Sala salaB = gravarSala("Sala B");
		Reserva ocupaB = reserva("2026-12-08T10:00", "2026-12-08T11:00");
		ocupaB.setSala(salaB);
		gravar(ocupaB);

		RegraNegocioException e = assertThrows(RegraNegocioException.class, () ->
		service.editar(r.getId(), salaB.getId(), null, null, null, usuario));

		assertEquals("Não foi possível reservar, houve um conflito.", e.getMessage());
		assertReservaInalterada(r);
	}

	@Test
	void naoEditaParaHorarioQueConflitaNaMesmaSala() {
		gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));
		Reserva r = gravar(reserva("2026-12-08T14:00", "2026-12-08T15:00"));

		RegraNegocioException e = assertThrows(RegraNegocioException.class, () ->
		service.editar(r.getId(), sala.getId(), null,
				horario("2026-12-08T10:30"), horario("2026-12-08T11:30"), usuario));

		assertEquals("Não foi possível reservar, houve um conflito.", e.getMessage());
		assertReservaInalterada(r);
	}

	@Test
	void moverSobrepondoElaMesmaNaoEhConflito() {
		Reserva r = gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));

		assertDoesNotThrow(() -> service.editar(r.getId(), sala.getId(), null,
				horario("2026-12-08T10:30"), horario("2026-12-08T11:30"), usuario));

		assertEquals(horario("2026-12-08T10:30"), reservaNoBanco(r.getId()).getInicioUtc());
	}

	@Test
	void outroUsuarioMesmoAdmNaoEdita() {
		Reserva r = gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));
		Usuario u2 = gravarUsuario("Tester", Perfil.ADMINISTRADOR);

		RegraNegocioException e = assertThrows(RegraNegocioException.class, () ->
		service.editar(r.getId(), sala.getId(), "Invasão", null, null, u2));

		assertEquals("Esta operação não é permitida.", e.getMessage());
		assertReservaInalterada(r);
	}

	@Test
	void naoEditaReservaQueJaComecou() {
		Reserva r = gravar(reserva("2026-12-07T08:00", "2026-12-07T09:30"));

		RegraNegocioException e = assertThrows(RegraNegocioException.class, () ->
		service.editar(r.getId(), sala.getId(), "Atrasada", null, null, usuario));

		assertEquals("A alteração só é permitida antes do início da reserva.", e.getMessage());
		assertReservaInalterada(r);
	}

	@Test
	void naoEditaExatamenteNoInicio() {
		Reserva r = gravar(reserva("2026-12-07T09:00", "2026-12-07T10:00"));

		RegraNegocioException e = assertThrows(RegraNegocioException.class, () ->
		service.editar(r.getId(), sala.getId(), "No limite", null, null, usuario));

		assertEquals("A alteração só é permitida antes do início da reserva.", e.getMessage());
		assertReservaInalterada(r);
	}

	@Test
	void naoEditaReservaCancelada() {
		Reserva r = reserva("2026-12-08T10:00", "2026-12-08T11:00");
		r.setStatus(StatusReserva.CANCELADA);
		gravar(r);

		RegraNegocioException e = assertThrows(RegraNegocioException.class, () ->
		service.editar(r.getId(), sala.getId(), "Ressuscitar", null, null, usuario));

		assertEquals("A alteração só é permitida antes do início da reserva.", e.getMessage());
		assertReservaInalterada(r);
	}

	@Test
	void novoHorarioInvalidoNaoAlteraNada() {
		Reserva r = gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));

		RegraNegocioException e = assertThrows(RegraNegocioException.class, () ->
		service.editar(r.getId(), sala.getId(), "Longa demais",
				horario("2026-12-08T10:00"), horario("2026-12-08T15:00"), usuario));

		assertEquals("A duração deve ser de no mínimo 15 minutos e no máximo 4 horas.", e.getMessage());
		assertReservaInalterada(r);
	}

	@Test
	void salaEhObrigatoria() {
		Reserva r = gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));

		RegraNegocioException e = assertThrows(RegraNegocioException.class, () ->
		service.editar(r.getId(), null, "Sem sala", null, null, usuario));

		assertEquals("A sala é obrigatório.", e.getMessage());
		assertReservaInalterada(r);
	}

	@Test
	void naoEditaParaSalaInexistente() {
		Reserva r = gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));

		RegraNegocioException e = assertThrows(RegraNegocioException.class, () ->
		service.editar(r.getId(), 999999L, null, null, null, usuario));

		assertEquals("A sala não existe.", e.getMessage());
		assertReservaInalterada(r);
	}

	@Test
	void naoEditaReservaInexistente() {
		RegraNegocioException e = assertThrows(RegraNegocioException.class, () ->
		service.editar(999999L, sala.getId(), null, null, null, usuario));

		assertEquals("A reserva não existe.", e.getMessage());
	}
	
	// CICLO DE VIDA
	
	@Test
	void ciicloDeVidaAlteraParaNaoCompareceu() {
		Reserva r = reserva("2026-12-07T08:44", "2026-12-07T11:00");
		gravar(r);

		service.processarCicloDeVida();

		assertEquals(StatusReserva.NAO_COMPARECEU, statusNoBanco(r.getId()));
	}
	
	@Test
	void cicloDeVidaNaoAlteraAConfirmada() {
		Reserva r = reserva("2026-12-07T08:45", "2026-12-07T11:00");
		gravar(r);

		service.processarCicloDeVida();

		assertEquals(StatusReserva.CONFIRMADA, statusNoBanco(r.getId()));
	}
	
	@Test
	void cicloDeVidaConcluiReservaEmUsoQueTerminou() {
		Reserva r = reserva("2026-12-07T08:00", "2026-12-07T09:00");
		r.setStatus(StatusReserva.EM_USO);
		
		gravar(r);

		service.processarCicloDeVida();

		assertEquals(StatusReserva.CONCLUIDA, statusNoBanco(r.getId()));
	}
	
	@Test
	void cicloDeVidaNaoAlteraEmUso() {
		Reserva r = reserva("2026-12-07T08:00", "2026-12-07T09:30");
		r.setStatus(StatusReserva.EM_USO);
		
		gravar(r);

		service.processarCicloDeVida();

		assertEquals(StatusReserva.EM_USO, statusNoBanco(r.getId()));
	}
	
	@Test
	void rodarDuasVezesSeguidas() {
		Reserva r = reserva("2026-12-07T08:00", "2026-12-07T09:00");
		r.setStatus(StatusReserva.EM_USO);
		
		gravar(r);

		assertEquals(1, service.processarCicloDeVida());
		
		assertEquals(StatusReserva.CONCLUIDA, statusNoBanco(r.getId()));
				
		assertEquals(0, service.processarCicloDeVida());
		
	}
}
