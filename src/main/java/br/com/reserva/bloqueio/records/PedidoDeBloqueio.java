package br.com.reserva.bloqueio.records;

import java.time.LocalDateTime;

public record PedidoDeBloqueio(Long salaId, LocalDateTime inicio, LocalDateTime fim, String motivo) {
}
