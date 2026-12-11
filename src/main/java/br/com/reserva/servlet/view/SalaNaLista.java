package br.com.reserva.servlet.view;

import java.util.List;
import java.util.Set;

public record SalaNaLista(Long id, String nome, int capacidade, String fuso, String funcionamento, String dias,
		List<String> recursos, Set<Long> recursoIds) {
}
