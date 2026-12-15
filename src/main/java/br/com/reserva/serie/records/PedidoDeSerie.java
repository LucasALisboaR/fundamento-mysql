package br.com.reserva.serie.records;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

import br.com.reserva.serie.enums.TipoRecorrencia;

public record PedidoDeSerie(Long salaId, String titulo, Integer participantes, LocalDate dataInicio, LocalDate dataFim,
		LocalTime horaInicio, LocalTime horaFim, TipoRecorrencia tipo, Set<DayOfWeek> diasSemana) {

}
