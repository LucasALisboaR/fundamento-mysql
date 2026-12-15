package br.com.reserva.bloqueio.records;

import java.util.List;

import br.com.reserva.reserva.Reserva;
import br.com.reserva.sala.Sala;

public record ReservasAfetadas(Sala sala, List<Reserva> reservas) {
}
