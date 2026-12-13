package br.com.reserva.bloqueio;

import java.util.List;

import br.com.reserva.reserva.Reserva;
import br.com.reserva.sala.Sala;

/** A sala do bloqueio e as reservas que ele cancela (na prévia) ou cancelou (na confirmação). */
public record ReservasAfetadas(Sala sala, List<Reserva> reservas) {
}
