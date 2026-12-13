package br.com.reserva.bloqueio;

import java.time.LocalDateTime;

/** Bloqueio como o administrador o descreve: início e fim no relógio da sala. */
public record PedidoDeBloqueio(Long salaId, LocalDateTime inicio, LocalDateTime fim, String motivo) {
}
