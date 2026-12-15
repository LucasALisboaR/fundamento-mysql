package br.com.reserva.sala.records;

import java.util.List;
import java.util.Set;

public record SalaNaLista(Long id, String nome, int capacidade, String fuso, String funcionamento, String dias,
		List<String> recursos, Set<Long> recursoIds, String abertura, String fechamento, Set<String> diasCodigos) {
}
