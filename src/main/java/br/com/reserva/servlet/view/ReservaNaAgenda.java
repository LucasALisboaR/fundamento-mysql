package br.com.reserva.servlet.view;

public record ReservaNaAgenda(Long id, String titulo, String dono, int participantes, String horario,
		String status, String statusTexto, boolean naLinhaDoTempo, double topo, double altura, boolean minha,
		boolean podeCancelar, boolean podeFazerCheckin) {
}
