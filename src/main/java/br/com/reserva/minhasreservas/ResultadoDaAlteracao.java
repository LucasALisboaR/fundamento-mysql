package br.com.reserva.minhasreservas;

import java.util.List;

import br.com.reserva.sala.Sala;
import br.com.reserva.serie.OcorrenciaConflitante;

public sealed interface ResultadoDaAlteracao {

	record Alterada(int quantidade) implements ResultadoDaAlteracao {
	}

	record ComConflito(Sala sala, List<OcorrenciaConflitante> conflitantes) implements ResultadoDaAlteracao {
	}
}
