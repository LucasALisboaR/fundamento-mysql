package br.com.reserva.serie.records;

import java.util.List;

public record PreviaDaSerie(List<Ocorrencia> livres, List<OcorrenciaConflitante> conflitantes) {

}
