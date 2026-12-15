package br.com.reserva.reserva;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import br.com.reserva.comum.ReservaIntegracaoBase;
import br.com.reserva.comum.excecoes.RegraNegocioException;
import br.com.reserva.reserva.enums.StatusReserva;
import br.com.reserva.usuario.Usuario;
import br.com.reserva.usuario.enums.Perfil;

class CancelarIntegracaoTest extends ReservaIntegracaoBase {

	@Test
	void donoCancelaAPropriaReservaAntesDoInicio() {
	    Reserva r = gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));

	    Reserva cancelada = service.cancelar(r.getId(), usuario);

	    assertEquals(r.getId(), cancelada.getId());
	    assertEquals(StatusReserva.CANCELADA, cancelada.getStatus());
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
		assertEquals("Essa reserva não pode ser cancelada após o início.", e.getMessage());
	}
	
	@Test
	void nCancelaExatamenteNoInicio() {
	    Reserva r = gravar(reserva("2026-12-07T09:00", "2026-12-07T10:00"));

	    RegraNegocioException e = assertThrows(RegraNegocioException.class, () -> service.cancelar(r.getId(), usuario));
		assertEquals("Essa reserva não pode ser cancelada após o início.", e.getMessage());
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
}
