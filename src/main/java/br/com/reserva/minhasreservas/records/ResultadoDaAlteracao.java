package br.com.reserva.minhasreservas.records;

import java.util.List;

import br.com.reserva.sala.Sala;
import br.com.reserva.serie.records.OcorrenciaConflitante;

public record ResultadoDaAlteracao(int quantidade, Sala sala, List<OcorrenciaConflitante> conflitantes) {

	public static ResultadoDaAlteracao alterada(int quantidade) {
		return new ResultadoDaAlteracao(quantidade, null, List.of());
	}

	public static ResultadoDaAlteracao comConflito(Sala sala, List<OcorrenciaConflitante> conflitantes) {
		return new ResultadoDaAlteracao(0, sala, conflitantes);
	}

	public boolean temConflito() {
		return !conflitantes.isEmpty();
	}
}
