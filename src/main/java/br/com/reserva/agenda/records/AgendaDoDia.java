package br.com.reserva.agenda.records;

import java.time.LocalDate;
import java.util.List;

import br.com.reserva.bloqueio.Bloqueio;
import br.com.reserva.reserva.Reserva;
import br.com.reserva.sala.Sala;

public record AgendaDoDia(List<Sala> salas, Sala sala, LocalDate dia, List<Reserva> reservas,
		List<Bloqueio> bloqueios) {
}
