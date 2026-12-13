package br.com.reserva.comum;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.Test;

/* RN01 (semiaberto) e RN02 (única fórmula de sobreposição), sem banco. */
class IntervaloTest {

	private static Intervalo de(String inicio, String fim) {
		return new Intervalo(Instant.parse("2026-12-08T" + inicio + ":00Z"), Instant.parse("2026-12-08T" + fim + ":00Z"));
	}

	@Test
	void intervalosEncostadosNaoSeSobrepoem() {
		assertFalse(de("10:00", "11:00").sobrepoe(de("11:00", "12:00")));
		assertFalse(de("11:00", "12:00").sobrepoe(de("10:00", "11:00")));
	}

	@Test
	void umMinutoEmComumJaSobrepoe() {
		assertTrue(de("10:00", "11:00").sobrepoe(de("10:59", "12:00")));
	}

	@Test
	void intervaloDentroDeOutroSobrepoeNosDoisSentidos() {
		assertTrue(de("09:00", "12:00").sobrepoe(de("10:00", "11:00")));
		assertTrue(de("10:00", "11:00").sobrepoe(de("09:00", "12:00")));
	}

	@Test
	void intervalosIguaisSeSobrepoem() {
		assertTrue(de("10:00", "11:00").sobrepoe(de("10:00", "11:00")));
	}

	@Test
	void duracaoEFimDepoisDoInicio() {
		assertEquals(Duration.ofMinutes(90), de("10:00", "11:30").duracao());
		assertTrue(de("10:00", "10:15").fimDepoisDoInicio());
		assertFalse(de("10:00", "10:00").fimDepoisDoInicio());
		assertFalse(de("11:00", "10:00").fimDepoisDoInicio());
	}
}
