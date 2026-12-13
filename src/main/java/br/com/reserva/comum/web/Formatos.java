package br.com.reserva.comum.web;

import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/* Formatos de data e hora das telas, num lugar só. */
public final class Formatos {

	public static final Locale PT_BR = Locale.forLanguageTag("pt-BR");
	public static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");
	/** Ex.: "ter., 08/12/2026". */
	public static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("EEE, dd/MM/yyyy", PT_BR);
	public static final DateTimeFormatter DIA_E_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

	private Formatos() {
	}

	/** "10:00 – 11:00", com as horas já no fuso da sala. */
	public static String horario(ZonedDateTime inicio, ZonedDateTime fim) {
		return HORA.format(inicio) + " – " + HORA.format(fim);
	}

	/** Opções de horário de 15 em 15 minutos, de {@code primeiro} até {@code ultimo} (inclusive). */
	public static List<String> horariosDe15Em15(LocalTime primeiro, LocalTime ultimo) {
		List<String> horarios = new ArrayList<>();
		for (LocalTime h = primeiro; !h.isAfter(ultimo); h = h.plusMinutes(15)) {
			horarios.add(HORA.format(h));
			if (h.equals(LocalTime.of(23, 45))) {
				break; // o próximo passo daria a volta para 00:00
			}
		}
		return horarios;
	}
}
