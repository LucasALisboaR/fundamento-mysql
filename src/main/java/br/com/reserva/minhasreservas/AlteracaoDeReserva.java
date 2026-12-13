package br.com.reserva.minhasreservas;

import java.time.LocalDate;
import java.time.LocalTime;

import br.com.reserva.serie.EscopoDaSerie;

/**
 * Alteração pedida na tela "Minhas reservas". Horas no relógio da sala de destino.
 * {@code dia} só vale para reserva avulsa; {@code escopo} só para reserva de série (RN13).
 */
public record AlteracaoDeReserva(Long reservaId, Long salaId, String titulo, LocalDate dia, LocalTime inicio,
		LocalTime fim, EscopoDaSerie escopo) {
}
