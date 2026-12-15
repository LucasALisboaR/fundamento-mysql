package br.com.reserva.minhasreservas.records;

import java.time.LocalDate;
import java.time.LocalTime;

import br.com.reserva.serie.enums.EscopoDaSerie;

public record AlteracaoDeReserva(Long reservaId, Long salaId, String titulo, LocalDate dia, LocalTime inicio,
		LocalTime fim, EscopoDaSerie escopo) {
}
