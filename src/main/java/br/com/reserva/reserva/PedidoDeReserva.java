package br.com.reserva.reserva;

import java.time.LocalDate;
import java.time.LocalTime;

public record PedidoDeReserva(Long salaId, String titulo, Integer participantes, LocalDate dia, LocalTime inicio,
		LocalTime fim) {
}
