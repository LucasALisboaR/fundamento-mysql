package br.com.reserva.serie;

import java.time.ZonedDateTime;

import br.com.reserva.comum.web.Formatos;
import br.com.reserva.sala.Sala;

public record OcorrenciaNaTela(String dia, String horario, String motivo) {

	/** {@code motivo} null = ocorrência livre. Horários mostrados no fuso da sala. */
	public static OcorrenciaNaTela de(Sala sala, Ocorrencia ocorrencia, String motivo) {
		ZonedDateTime inicio = sala.local(ocorrencia.inicio());
		ZonedDateTime fim = sala.local(ocorrencia.fim());
		return new OcorrenciaNaTela(Formatos.DIA.format(inicio), Formatos.horario(inicio, fim), motivo);
	}

	public boolean livre() {
		return motivo == null;
	}
}
