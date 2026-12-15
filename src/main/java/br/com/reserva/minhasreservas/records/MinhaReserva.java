package br.com.reserva.minhasreservas.records;

public record MinhaReserva(Long id, String titulo, Long salaId, String sala, String dia, String diaIso, String horario,
		String status, String statusTexto, boolean deSerie, boolean podeAlterar, boolean podeFazerCheckin) {
}
