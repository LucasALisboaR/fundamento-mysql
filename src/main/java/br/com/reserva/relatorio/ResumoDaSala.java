package br.com.reserva.relatorio;

import java.util.Map;

import br.com.reserva.reserva.enums.StatusReserva;
import br.com.reserva.sala.Sala;

public record ResumoDaSala(Sala sala, Map<StatusReserva, Long> quantidadePorStatus) {

	public long quantidade(StatusReserva status) {
		return quantidadePorStatus.getOrDefault(status, 0L);
	}

	public long total() {
		return quantidadePorStatus.values().stream().mapToLong(Long::longValue).sum();
	}

	public Integer taxaDeNaoComparecimento() {
		long faltas = quantidade(StatusReserva.NAO_COMPARECEU);
		long comCheckinDecidido = faltas + quantidade(StatusReserva.EM_USO) + quantidade(StatusReserva.CONCLUIDA);
		if (comCheckinDecidido == 0) {
			return null;
		}
		return (int) Math.round(100.0 * faltas / comCheckinDecidido);
	}
}
