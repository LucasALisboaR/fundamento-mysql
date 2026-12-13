package br.com.reserva.serie;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

public record PedidoDeSerie(Long salaId, String titulo, Integer participantes, LocalDate dataInicio, LocalDate dataFim,
		LocalTime horaInicio, LocalTime horaFim, TipoRecorrencia tipo, Set<DayOfWeek> diasSemana) {

}
