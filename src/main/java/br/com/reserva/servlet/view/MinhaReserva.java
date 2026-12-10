package br.com.reserva.servlet.view;

public record MinhaReserva(Long id, String titulo, Long salaId, String sala, String dia, String diaIso,
		String horario, String status, String statusTexto, boolean deSerie, boolean podeAlterar,
		boolean podeFazerCheckin) {
}
