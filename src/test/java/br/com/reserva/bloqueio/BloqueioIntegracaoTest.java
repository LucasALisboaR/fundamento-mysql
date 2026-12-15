package br.com.reserva.bloqueio;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import br.com.reserva.comum.ReservaIntegracaoBase;
import br.com.reserva.comum.excecoes.RegraNegocioException;
import br.com.reserva.reserva.Reserva;
import br.com.reserva.sala.Sala;

class BloqueioIntegracaoTest extends ReservaIntegracaoBase {

	private static final String SALA_BLOQUEADA = "Existe um bloqueio na sala selecionada.";

	@Test
	void naoReservaDentroDoBloqueio() {
		gravarBloqueio(sala, "2026-12-08T10:00", "2026-12-08T12:00");
		Reserva r = reserva("2026-12-08T11:00", "2026-12-08T11:30");

		RegraNegocioException e = assertThrows(RegraNegocioException.class, () -> service.reservar(r));

		assertEquals(SALA_BLOQUEADA, e.getMessage());
		assertEquals(0L, contarReservas());
	}

	@Test
	void reservaEncostadaNoFimDoBloqueioPassa() {
		gravarBloqueio(sala, "2026-12-08T10:00", "2026-12-08T12:00");
		Reserva r = reserva("2026-12-08T12:00", "2026-12-08T13:00");

		assertDoesNotThrow(() -> service.reservar(r));
		assertEquals(1L, contarReservas());
	}

	@Test
	void bloqueioEmOutraSalaNaoAtrapalha() {
		Sala salaB = gravarSala("Sala B");
		gravarBloqueio(salaB, "2026-12-08T10:00", "2026-12-08T12:00");
		Reserva r = reserva("2026-12-08T10:00", "2026-12-08T11:00");

		assertDoesNotThrow(() -> service.reservar(r));
		assertEquals(1L, contarReservas());
	}

	@Test
	void naoEditaHorarioParaDentroDoBloqueio() {
		gravarBloqueio(sala, "2026-12-08T14:00", "2026-12-08T16:00");
		Reserva r = gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));

		RegraNegocioException e = assertThrows(RegraNegocioException.class, () ->
		service.editar(r.getId(), sala.getId(), null,
				horario("2026-12-08T14:00"), horario("2026-12-08T15:00"), usuario));

		assertEquals(SALA_BLOQUEADA, e.getMessage());
		assertReservaInalterada(r);
	}

	@Test
	void naoMudaSoASalaParaUmaSalaBloqueada() {
		Sala salaB = gravarSala("Sala B");
		gravarBloqueio(salaB, "2026-12-08T10:00", "2026-12-08T12:00");
		Reserva r = gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));

		RegraNegocioException e = assertThrows(RegraNegocioException.class, () ->
		service.editar(r.getId(), salaB.getId(), null, null, null, usuario));

		assertEquals(SALA_BLOQUEADA, e.getMessage());
		assertReservaInalterada(r);
	}
	
	@Test
	void cancelaAsConfirmadasQueSeSobrepoem() {
		Sala salaB = gravarSala("Sala B");
		gravarBloqueio(salaB, "2026-12-08T10:00", "2026-12-08T12:00");
		Reserva r = gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));

		RegraNegocioException e = assertThrows(RegraNegocioException.class, () ->
		service.editar(r.getId(), salaB.getId(), null, null, null, usuario));

		assertEquals(SALA_BLOQUEADA, e.getMessage());
		assertReservaInalterada(r);
	}
}
