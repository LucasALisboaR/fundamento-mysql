package br.com.reservas.model;

import java.time.ZoneId;

import javax.persistence.AttributeConverter;

public class ZoneIdConverter implements AttributeConverter<ZoneId, String> {
    @Override
    public String convertToDatabaseColumn(ZoneId zona) {
		return zona.getId().toString();
    }

    @Override
    public ZoneId convertToEntityAttribute(String texto) {
		return ZoneId.of(texto);
    }
}
