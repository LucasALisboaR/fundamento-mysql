package br.com.reserva.minhasreservas;

import java.time.LocalDate;
import java.time.LocalTime;

import br.com.reserva.serie.EscopoDaSerie;

public record AlteracaoDeReserva(Long reservaId, Long salaId, String titulo, LocalDate dia, LocalTime inicio,
		LocalTime fim, EscopoDaSerie escopo) {
}
