package br.com.reserva.sala;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

/* Conversões de fuso da sala: todo horário local vira instante UTC por aqui. */
class SalaTest {

	private final Sala saoPaulo = sala("America/Sao_Paulo");
	private final Sala novaYork = sala("America/New_York");

	private static Sala sala(String fuso) {
		Sala s = new Sala("Sala", 10, ZoneId.of(fuso), LocalTime.of(7, 0), LocalTime.of(20, 0));
		s.addDiaFuncionamento(DayOfWeek.MONDAY);
		return s;
	}

	@Test
	void mesmoHorarioLocalViraInstantesDiferentesConformeOFuso() {
		LocalDate dia = LocalDate.of(2026, 12, 7);

		assertEquals(Instant.parse("2026-12-07T13:00:00Z"), saoPaulo.instante(dia, LocalTime.of(10, 0)));
		assertEquals(Instant.parse("2026-12-07T15:00:00Z"), novaYork.instante(dia, LocalTime.of(10, 0)));
	}

	@Test
	void horarioDeVeraoDeNovaYorkMudaOInstante() {
		LocalTime dez = LocalTime.of(10, 0);

		assertEquals(Instant.parse("2026-03-06T15:00:00Z"), novaYork.instante(LocalDate.of(2026, 3, 6), dez));
		assertEquals(Instant.parse("2026-03-09T14:00:00Z"), novaYork.instante(LocalDate.of(2026, 3, 9), dez));
	}

	@Test
	void diaEContadoNoFusoDaSalaENaoEmUtc() {
		LocalDate dia = LocalDate.of(2026, 12, 7);

		assertEquals(Instant.parse("2026-12-07T03:00:00Z"), saoPaulo.inicioDoDia(dia));
		assertEquals(Instant.parse("2026-12-08T03:00:00Z"), saoPaulo.dia(dia).fim());
	}

	@Test
	void hojeDependeDoFusoDaSala() {
		// 01:30 UTC de terça ainda é segunda à noite em São Paulo.
		Clock clock = Clock.fixed(Instant.parse("2026-12-08T01:30:00Z"), ZoneOffset.UTC);

		assertEquals(LocalDate.of(2026, 12, 7), saoPaulo.hoje(clock));
		assertEquals(LocalTime.of(22, 30), saoPaulo.local(clock.instant()).toLocalTime());
	}

	@Test
	void funcionaSoNosDiasCadastrados() {
		assertTrue(saoPaulo.funcionaEm(LocalDate.of(2026, 12, 7)));
		assertFalse(saoPaulo.funcionaEm(LocalDate.of(2026, 12, 8)));
	}
}
