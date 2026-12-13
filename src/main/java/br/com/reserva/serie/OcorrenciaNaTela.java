package br.com.reserva.serie;

public record OcorrenciaNaTela(String dia, String horario, String motivo) {

	public boolean livre() {
		return motivo == null;
	}
}
