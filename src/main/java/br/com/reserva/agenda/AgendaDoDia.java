package br.com.reserva.agenda;

import java.time.LocalDate;
import java.util.List;

import br.com.reserva.bloqueio.Bloqueio;
import br.com.reserva.reserva.Reserva;
import br.com.reserva.sala.Sala;

/**
 * O que a agenda mostra: a sala escolhida num dia (no fuso dela), com as reservas
 * de qualquer status e os bloqueios que tocam o dia. {@code sala} é null quando
 * não há nenhuma sala cadastrada.
 */
public record AgendaDoDia(List<Sala> salas, Sala sala, LocalDate dia, List<Reserva> reservas,
		List<Bloqueio> bloqueios) {
}
