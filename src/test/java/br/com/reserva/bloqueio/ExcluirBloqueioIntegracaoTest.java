package br.com.reserva.bloqueio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import br.com.reserva.comum.ReservaIntegracaoBase;
import br.com.reserva.comum.excecoes.RegraNegocioException;
import br.com.reserva.reserva.Reserva;
import br.com.reserva.reserva.enums.StatusReserva;
import br.com.reserva.usuario.Usuario;
import br.com.reserva.usuario.enums.Perfil;

class ExcluirBloqueioIntegracaoTest extends ReservaIntegracaoBase {

	private Usuario admin;

	@BeforeEach
	void criarAdmin() {
		admin = gravarUsuario("Admin", Perfil.ADMINISTRADOR);
	}

	private void assertRecusa(String mensagem, Executable acao) {
		RegraNegocioException e = assertThrows(RegraNegocioException.class, acao);
		assertEquals(mensagem, e.getMessage());
	}

	@Test
	void adminExcluiBloqueioFuturo() {
		Bloqueio bloqueio = gravarBloqueio(sala, "2026-12-08T10:00", "2026-12-08T12:00");

		bloqueioService.excluir(bloqueio.getId(), admin);

		assertEquals(0, contarBloqueios());
	}

	@Test
	void adminExcluiBloqueioEmAndamento() {
		Bloqueio bloqueio = gravarBloqueio(sala, "2026-12-07T08:00", "2026-12-07T10:00");

		bloqueioService.excluir(bloqueio.getId(), admin);

		assertEquals(0, contarBloqueios());
	}

	@Test
	void bloqueioJaTerminadoNaoEExcluido() {
		Bloqueio bloqueio = gravarBloqueio(sala, "2026-12-04T08:00", "2026-12-04T10:00");

		assertRecusa("O bloqueio já terminou.", () -> bloqueioService.excluir(bloqueio.getId(), admin));

		assertEquals(1, contarBloqueios());
	}

	@Test
	void colaboradorNaoExclui() {
		Bloqueio bloqueio = gravarBloqueio(sala, "2026-12-08T10:00", "2026-12-08T12:00");

		assertRecusa("Esta operação não é permitida.", () -> bloqueioService.excluir(bloqueio.getId(), usuario));

		assertEquals(1, contarBloqueios());
	}

	@Test
	void bloqueioInexistenteRecusa() {
		assertRecusa("Bloqueio não existe.", () -> bloqueioService.excluir(999_999L, admin));
	}

	@Test
	void depoisDeExcluirOHorarioPodeSerReservado() {
		Bloqueio bloqueio = gravarBloqueio(sala, "2026-12-08T10:00", "2026-12-08T12:00");
		assertThrows(RegraNegocioException.class,
				() -> service.reservar(reserva("2026-12-08T10:00", "2026-12-08T11:00")));

		bloqueioService.excluir(bloqueio.getId(), admin);
		service.reservar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));

		assertEquals(1, contarReservas());
	}

	@Test
	void reservasCanceladasPeloBloqueioContinuamCanceladas() {
		Reserva afetada = gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));
		bloqueioService.bloquear(sala.getId(), horario("2026-12-08T09:00"), horario("2026-12-08T12:00"), "Pintura",
				admin);
		Long bloqueioId = idDoUnicoBloqueio();

		bloqueioService.excluir(bloqueioId, admin);

		assertEquals(StatusReserva.CANCELADA, statusNoBanco(afetada.getId()));
	}

	private Long idDoUnicoBloqueio() {
		try (var session = sessionFactory().openSession()) {
			return session.createQuery("select b.id from Bloqueio b", Long.class).getSingleResult();
		}
	}
}
