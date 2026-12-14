package br.com.reserva.bloqueio;

import java.time.LocalDateTime;

public record PedidoDeBloqueio(Long salaId, LocalDateTime inicio, LocalDateTime fim, String motivo) {
}
