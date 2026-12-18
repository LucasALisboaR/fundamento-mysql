package br.com.reserva.servlet.view;

import java.time.LocalTime;
import java.util.List;
import java.util.Set;

public record SalaNaLista(Long id, String nome, int capacidade, String fuso, String funcionamento, String dias,
		Boolean ativa, LocalTime abertura, LocalTime fechamento, List<String> recursos, Set<Long> recursoIds) {
}
