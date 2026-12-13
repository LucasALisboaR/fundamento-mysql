package br.com.reserva.minhasreservas;

public record ReservaEmEdicao(Long id, String titulo, Long salaId, String sala, String dia, String diaIso,
		String inicio, String fim, boolean deSerie) {
}
