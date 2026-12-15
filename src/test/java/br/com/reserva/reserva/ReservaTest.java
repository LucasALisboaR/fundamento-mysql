package br.com.reserva.reserva;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;

import org.junit.jupiter.api.Test;

import br.com.reserva.comum.excecoes.RegraNegocioException;
import br.com.reserva.reserva.enums.StatusReserva;
import br.com.reserva.usuario.Usuario;
import br.com.reserva.usuario.enums.Perfil;

/* Regras da própria reserva (dono, janela de check-in, transições), sem banco. */
class ReservaTest {

	private static final Instant INICIO = Instant.parse("2026-12-08T13:00:00Z");

	private final Usuario dono = usuario(1L, Perfil.COLABORADOR);
	private final Usuario outro = usuario(2L, Perfil.COLABORADOR);
	private final Usuario admin = usuario(3L, Perfil.ADMINISTRADOR);

	private static Usuario usuario(Long id, Perfil perfil) {
		Usuario u = new Usuario("U" + id, perfil);
		u.setId(id);
		return u;
	}

	private Reserva reserva(StatusReserva status) {
		return new Reserva("Reunião", INICIO, INICIO.plusSeconds(3600), 4, status, null, null, dono, null);
	}

	private static Instant mais(long minutos, long segundos) {
		return INICIO.plusSeconds(minutos * 60 + segundos);
	}

	@Test
	void donoEComparadoPeloId() {
		Usuario mesmoDonoEmOutraInstancia = usuario(1L, Perfil.COLABORADOR);
		Reserva r = reserva(StatusReserva.CONFIRMADA);

		assertTrue(r.ehDe(mesmoDonoEmOutraInstancia));
		assertFalse(r.ehDe(outro));
		assertFalse(r.ehDe(null));
	}

	@Test
	void cancelarEDoDonoOuDeAdministrador() {
		Reserva r = reserva(StatusReserva.CONFIRMADA);

		assertTrue(r.podeSerGerenciadaPor(dono));
		assertTrue(r.podeSerGerenciadaPor(admin));
		assertFalse(r.podeSerGerenciadaPor(outro));
	}

	@Test
	void janelaDeCheckinVaiDoInicioAteOFimDoMinuto15() {
		Reserva r = reserva(StatusReserva.CONFIRMADA);

		assertFalse(r.dentroDaJanelaDeCheckin(mais(0, -1)));
		assertTrue(r.dentroDaJanelaDeCheckin(INICIO));
		assertTrue(r.dentroDaJanelaDeCheckin(mais(15, 59)));
		assertFalse(r.dentroDaJanelaDeCheckin(mais(16, 0)));
	}

	@Test
	void soAguardaCheckinQuemEstaConfirmada() {
		assertTrue(reserva(StatusReserva.CONFIRMADA).aguardandoCheckin(INICIO));
		assertFalse(reserva(StatusReserva.EM_USO).aguardandoCheckin(INICIO));
		assertFalse(reserva(StatusReserva.CANCELADA).aguardandoCheckin(INICIO));
	}

	@Test
	void soAlteraConfirmadaQueAindaNaoComecou() {
		assertTrue(reserva(StatusReserva.CONFIRMADA).podeSerAlterada(mais(0, -1)));
		assertFalse(reserva(StatusReserva.CONFIRMADA).podeSerAlterada(INICIO));
		assertFalse(reserva(StatusReserva.EM_USO).podeSerAlterada(mais(-10, 0)));
	}

	@Test
	void podeSerCanceladaJuntaHorarioEPermissao() {
		Reserva r = reserva(StatusReserva.CONFIRMADA);
		Instant antes = mais(-5, 0);

		assertTrue(r.podeSerCanceladaPor(dono, antes));
		assertTrue(r.podeSerCanceladaPor(admin, antes));
		assertFalse(r.podeSerCanceladaPor(outro, antes));
		assertFalse(r.podeSerCanceladaPor(dono, INICIO));
	}

	@Test
	void cancelarMudaOStatusSoAPartirDeConfirmada() {
		Reserva r = reserva(StatusReserva.CONFIRMADA);
		r.cancelar();
		assertEquals(StatusReserva.CANCELADA, r.getStatus());

		RegraNegocioException e = assertThrows(RegraNegocioException.class,
				() -> reserva(StatusReserva.EM_USO).cancelar());
		assertEquals("A reserva não pode ser cancelada.", e.getMessage());
	}

	@Test
	void checkinMudaParaEmUsoEGuardaOMomento() {
		Reserva r = reserva(StatusReserva.CONFIRMADA);
		Instant agora = mais(3, 0);

		r.registrarCheckin(agora);

		assertEquals(StatusReserva.EM_USO, r.getStatus());
		assertEquals(agora, r.getCheckinEm());
		RegraNegocioException e = assertThrows(RegraNegocioException.class,
				() -> reserva(StatusReserva.CANCELADA).registrarCheckin(agora));
		assertEquals("A reserva não pode ser considerada em uso.", e.getMessage());
	}

	@Test
	void canceladaENaoCompareceuLiberamOHorario() {
		assertTrue(StatusReserva.CONFIRMADA.ocupaHorario());
		assertTrue(StatusReserva.EM_USO.ocupaHorario());
		assertTrue(StatusReserva.CONCLUIDA.ocupaHorario());
		assertFalse(StatusReserva.CANCELADA.ocupaHorario());
		assertFalse(StatusReserva.NAO_COMPARECEU.ocupaHorario());
	}
}
