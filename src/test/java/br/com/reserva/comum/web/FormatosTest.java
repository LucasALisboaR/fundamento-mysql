package br.com.reserva.comum.web;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

class FormatosTest {

	@Test
	void horariosDoDiaVaoDaMeiaNoiteAte2345De15Em15() {
		List<String> horarios = Formatos.horariosDoDia();

		assertEquals("00:00", horarios.get(0));
		assertEquals("00:15", horarios.get(1));
		assertEquals("23:45", horarios.get(horarios.size() - 1));
		assertEquals(96, horarios.size());
	}
}
