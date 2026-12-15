package br.com.reserva.bloqueio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import br.com.reserva.bloqueio.records.PedidoDeBloqueio;
import br.com.reserva.bloqueio.records.ReservasAfetadas;
import br.com.reserva.comum.ReservaIntegracaoBase;
import br.com.reserva.comum.excecoes.AcessoNegadoException;
import br.com.reserva.comum.excecoes.RegraNegocioException;
import br.com.reserva.reserva.Reserva;
import br.com.reserva.reserva.enums.StatusReserva;
import br.com.reserva.usuario.Usuario;
import br.com.reserva.usuario.enums.Perfil;

/*
 * Bloqueio pedido pela tela: início e fim no relógio da sala. A prévia valida
 * as mesmas regras da confirmação (antes o erro só aparecia ao confirmar).
 */
class PedidoDeBloqueioIntegracaoTest extends ReservaIntegracaoBase {

	private Usuario admin() {
		return gravarUsuario("Admin", Perfil.ADMINISTRADOR);
	}

	private PedidoDeBloqueio pedido(String inicioLocal, String fimLocal, String motivo) {
		return new PedidoDeBloqueio(sala.getId(), LocalDateTime.parse(inicioLocal), LocalDateTime.parse(fimLocal),
				motivo);
	}

	@Test
	void previaLeOPeriodoNoFusoDaSala() {
		Reserva r = gravar(reserva("2026-12-08T10:30", "2026-12-08T11:30"));

		ReservasAfetadas previa = bloqueioService.previa(pedido("2026-12-08T10:00", "2026-12-08T12:00", "Pintura"),
				admin());

		assertEquals(sala.getId(), previa.sala().getId());
		assertEquals(List.of(r.getId()), previa.reservas().stream().map(Reserva::getId).toList());
		assertEquals(0, contarBloqueios());
	}

	@Test
	void previaRecusaInicioNoPassado() {
		RegraNegocioException e = assertThrows(RegraNegocioException.class, () -> bloqueioService
				.previa(pedido("2026-12-07T08:00", "2026-12-07T12:00", "Pintura"), admin()));

		assertEquals("O início não pode estar no passado.", e.getMessage());
	}

	@Test
	void previaRecusaFimAntesDoInicioEMotivoEmBranco() {
		Usuario admin = admin();

		assertEquals("O fim deve ser depois do inicio.", assertThrows(RegraNegocioException.class,
				() -> bloqueioService.previa(pedido("2026-12-08T12:00", "2026-12-08T10:00", "Pintura"), admin))
				.getMessage());
		assertEquals("O motivo deve ser informado.", assertThrows(RegraNegocioException.class,
				() -> bloqueioService.previa(pedido("2026-12-08T10:00", "2026-12-08T12:00", " "), admin))
				.getMessage());
	}

	@Test
	void previaEConfirmacaoSoParaAdministrador() {
		PedidoDeBloqueio pedido = pedido("2026-12-08T10:00", "2026-12-08T12:00", "Pintura");

		assertThrows(AcessoNegadoException.class, () -> bloqueioService.previa(pedido, usuario));
		assertThrows(AcessoNegadoException.class, () -> bloqueioService.bloquear(pedido, usuario));
		assertEquals(0, contarBloqueios());
	}

	@Test
	void confirmarGravaNoFusoDaSalaECancelaAsAfetadas() {
		Reserva r = gravar(reserva("2026-12-08T10:30", "2026-12-08T11:30"));

		ReservasAfetadas resultado = bloqueioService
				.bloquear(pedido("2026-12-08T10:00", "2026-12-08T12:00", "Pintura"), admin());

		assertEquals(sala.getId(), resultado.sala().getId());
		assertEquals(1, resultado.reservas().size());
		assertEquals(StatusReserva.CANCELADA, statusNoBanco(r.getId()));
		assertEquals(1, contarBloqueios());
	}
}
