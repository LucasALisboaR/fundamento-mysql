package br.com.reserva.reserva;

import java.time.LocalDate;
import java.time.LocalTime;

/** Reserva avulsa como o usuário a descreve: dia e horas no relógio da sala. */
public record PedidoDeReserva(Long salaId, String titulo, Integer participantes, LocalDate dia, LocalTime inicio,
		LocalTime fim) {
}
