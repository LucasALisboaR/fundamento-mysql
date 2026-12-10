package br.com.reserva.service.dto;

import java.util.List;

public record PreviaDaSerie(List<Ocorrencia> livres, List<OcorrenciaConflitante> conflitantes) {

}
