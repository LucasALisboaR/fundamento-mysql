package br.com.reserva.minhasreservas;

import java.util.List;

import br.com.reserva.sala.Sala;
import br.com.reserva.serie.OcorrenciaConflitante;

/**
 * Resultado de alterar uma reserva: ou deu certo, ou nada foi gravado porque
 * alguma ocorrência entraria em conflito (edição de série, tudo ou nada).
 */
public sealed interface ResultadoDaAlteracao {

	record Alterada(int quantidade) implements ResultadoDaAlteracao {
	}

	/** {@code sala} é a sala de destino, para mostrar os horários no fuso dela. */
	record ComConflito(Sala sala, List<OcorrenciaConflitante> conflitantes) implements ResultadoDaAlteracao {
	}
}
