package br.com.reserva.comum;

import java.time.Duration;
import java.time.Instant;

public record Intervalo(Instant inicio, Instant fim) {

	public boolean sobrepoe(Intervalo outro) {
		return inicio.isBefore(outro.fim) && fim.isAfter(outro.inicio);
	}

	public boolean fimDepoisDoInicio() {
		return fim.isAfter(inicio);
	}

	public Duration duracao() {
		return Duration.between(inicio, fim);
	}
}
