package br.com.reserva.comum;

import java.time.ZoneId;

import javax.persistence.AttributeConverter;

public class ZoneIdConverter implements AttributeConverter<ZoneId, String> {
    @Override
    public String convertToDatabaseColumn(ZoneId zona) {
		return zona ==  null ? null : zona.getId();
    }

    @Override
    public ZoneId convertToEntityAttribute(String texto) {
		return texto == null ? null : ZoneId.of(texto);
    }
}
