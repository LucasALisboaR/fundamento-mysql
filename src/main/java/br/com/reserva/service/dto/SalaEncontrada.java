package br.com.reserva.service.dto;

import java.util.List;

import br.com.reserva.model.Sala;

public record SalaEncontrada(Sala sala, List<String> recursosFaltando) {

}
