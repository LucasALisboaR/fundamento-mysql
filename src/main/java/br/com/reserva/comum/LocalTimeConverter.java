package br.com.reserva.comum;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

import javax.persistence.AttributeConverter;

/*
 * Grava LocalTime como TEXTO ("07:00:00") numa coluna TIME.
 *
 * o Hibernate 5.6 converte também
 * LocalTime para UTC (07:00 em SP vira 10:00 no banco). Horário de funcionamento
 * é horário de RELÓGIO LOCAL da sala, não um instante: não pode ser convertido.
 */
public class LocalTimeConverter implements AttributeConverter<LocalTime, String> {

	private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("HH:mm:ss");

	@Override
	public String convertToDatabaseColumn(LocalTime hora) {
		return hora == null ? null : hora.format(FORMATO);
	}

	@Override
	public LocalTime convertToEntityAttribute(String texto) {
		return texto == null ? null : LocalTime.parse(texto);
	}
}
