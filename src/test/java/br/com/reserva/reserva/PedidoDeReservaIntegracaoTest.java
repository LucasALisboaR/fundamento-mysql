package br.com.reserva.reserva;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.time.LocalTime;

import org.junit.jupiter.api.Test;

import br.com.reserva.comum.ReservaIntegracaoBase;
import br.com.reserva.comum.excecoes.NaoEncontradoException;
import br.com.reserva.comum.excecoes.RegraNegocioException;
import br.com.reserva.reserva.enums.StatusReserva;
import br.com.reserva.reserva.records.PedidoDeReserva;

/* Reserva pedida pela tela: dia e horas no relógio da sala; a conversão é do service. */
class PedidoDeReservaIntegracaoTest extends ReservaIntegracaoBase {

	private PedidoDeReserva pedido(Long salaId, String titulo) {
		return new PedidoDeReserva(salaId, titulo, 5, LocalDate.parse("2026-12-08"), LocalTime.of(10, 0),
				LocalTime.of(11, 0));
	}

	@Test
	void montaOsInstantesNoFusoDaSala() {
		Reserva criada = service.reservar(pedido(sala.getId(), "  Planejamento  "), usuario);

		Reserva noBanco = reservaNoBanco(criada.getId());
		assertEquals("Planejamento", noBanco.getTitulo());
		assertEquals(horario("2026-12-08T10:00"), noBanco.getInicioUtc());
		assertEquals(horario("2026-12-08T11:00"), noBanco.getFimUtc());
		assertEquals(StatusReserva.CONFIRMADA, noBanco.getStatus());
	}

	@Test
	void tituloEmBrancoERecusado() {
		RegraNegocioException e = assertThrows(RegraNegocioException.class,
				() -> service.reservar(pedido(sala.getId(), " "), usuario));

		assertEquals("Informe o título da reserva.", e.getMessage());
		assertEquals(0, contarReservas());
	}

	@Test
	void salaInexistenteERecusada() {
		NaoEncontradoException e = assertThrows(NaoEncontradoException.class,
				() -> service.reservar(pedido(999_999L, "Planejamento"), usuario));

		assertEquals("A sala não existe.", e.getMessage());
		assertEquals(0, contarReservas());
	}
}
