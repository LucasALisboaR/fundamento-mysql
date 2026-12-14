package br.com.reserva.comum.web;

import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class Formatos {

	public static final Locale PT_BR = Locale.forLanguageTag("pt-BR");
	public static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");
	public static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("EEE, dd/MM/yyyy", PT_BR);
	public static final DateTimeFormatter DIA_E_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

	private Formatos() {
	}

	public static List<String> horariosDoDia() {
		return horariosDe15Em15(LocalTime.MIDNIGHT, LocalTime.of(23, 45));
	}

	public static String horario(ZonedDateTime inicio, ZonedDateTime fim) {
		return HORA.format(inicio) + " – " + HORA.format(fim);
	}

	public static List<String> horariosDe15Em15(LocalTime primeiro, LocalTime ultimo) {
		List<String> horarios = new ArrayList<>();
		for (LocalTime h = primeiro; !h.isAfter(ultimo); h = h.plusMinutes(15)) {
			horarios.add(HORA.format(h));
			if (h.equals(LocalTime.of(23, 45))) {
				break;
			}
		}
		return horarios;
	}
}
