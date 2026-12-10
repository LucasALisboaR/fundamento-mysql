package br.com.reserva.servlet.view;

public record OcorrenciaNaTela(String dia, String horario, String motivo) {

	public boolean livre() {
		return motivo == null;
	}
}
