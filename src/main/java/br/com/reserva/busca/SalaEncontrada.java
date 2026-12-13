package br.com.reserva.busca;

import java.util.List;

import br.com.reserva.sala.Sala;

public record SalaEncontrada(Sala sala, List<String> recursosFaltando) {

}
