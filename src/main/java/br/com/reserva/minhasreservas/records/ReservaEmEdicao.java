package br.com.reserva.minhasreservas.records;

public record ReservaEmEdicao(Long id, String titulo, Long salaId, String sala, String dia, String diaIso,
		String inicio, String fim, boolean deSerie) {
}
