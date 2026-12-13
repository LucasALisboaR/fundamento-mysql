package br.com.reserva.comum;

import java.time.Duration;
import java.time.Instant;

/*
 * Intervalo SEMIABERTO [inicio, fim) em instantes UTC (RN01).
 *
 * sobrepoe() é a única fórmula de conflito aceita (RN02). As consultas HQL de
 * ReservaDAO.existeConflito e BloqueioDAO.existeBloqueio usam a mesma
 * comparação ("inicio < :fim AND fim > :inicio"); se uma mudar, a outra muda.
 */
public record Intervalo(Instant inicio, Instant fim) {

	/** RN01 + RN02: 10:00–11:00 e 11:00–12:00 NÃO se sobrepõem. */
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
