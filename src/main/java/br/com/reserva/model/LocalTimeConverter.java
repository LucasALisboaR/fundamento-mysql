package br.com.reserva.model;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

import javax.persistence.AttributeConverter;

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
