package br.com.reserva.agenda;

public record BloqueioNaAgenda(Long id, String motivo, String horario, double topo, double altura,
		boolean podeExcluir) {
}
