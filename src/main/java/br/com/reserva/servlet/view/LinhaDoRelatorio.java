package br.com.reserva.servlet.view;

public record LinhaDoRelatorio(Long salaId, String sala, long confirmadas, long emUso, long concluidas,
		long canceladas, long naoCompareceu, long total, String taxaDeNaoComparecimento) {
}
