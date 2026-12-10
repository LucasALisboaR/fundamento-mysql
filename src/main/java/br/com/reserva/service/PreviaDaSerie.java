package br.com.reserva.service;

import java.util.List;

public record PreviaDaSerie(List<Ocorrencia> livres, List<OcorrenciaConflitante> conflitantes) {

}
