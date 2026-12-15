package br.com.reserva.reserva;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import br.com.reserva.comum.ReservaIntegracaoBase;
import br.com.reserva.comum.excecoes.RegraNegocioException;
import br.com.reserva.reserva.enums.StatusReserva;

class ReservarIntegracaoTest extends ReservaIntegracaoBase {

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
	void vinteThreadsNoMesmoHorarioSoUmaReservaCriada() throws Exception {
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
}
