package br.com.reserva.reserva.listener;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import br.com.reserva.comum.ReservaIntegracaoBase;
import br.com.reserva.reserva.Reserva;
import br.com.reserva.reserva.enums.StatusReserva;

class CicloDeVidaIntegracaoTest extends ReservaIntegracaoBase {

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
