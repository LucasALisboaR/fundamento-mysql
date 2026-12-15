package br.com.reserva.reserva;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;

import org.junit.jupiter.api.Test;

import br.com.reserva.comum.ReservaIntegracaoBase;
import br.com.reserva.comum.excecoes.RegraNegocioException;
import br.com.reserva.reserva.enums.StatusReserva;
import br.com.reserva.usuario.Usuario;
import br.com.reserva.usuario.enums.Perfil;

class CheckinIntegracaoTest extends ReservaIntegracaoBase {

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
}
