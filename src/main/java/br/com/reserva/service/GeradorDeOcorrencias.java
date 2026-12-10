package br.com.reserva.service;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import br.com.reserva.model.Sala;
import br.com.reserva.model.TipoRecorrencia;
import br.com.reserva.service.dto.Ocorrencia;

public class GeradorDeOcorrencias {

	private GeradorDeOcorrencias() {
	}

	public static List<Ocorrencia> gerar(Sala sala, LocalDate dataInicio, LocalDate dataFim, LocalTime horaInicio,
			LocalTime horaFim, TipoRecorrencia tipo, Set<DayOfWeek> diasSemana) {
		return switch (tipo) {
		case DIARIA -> gerarDiaria(sala, dataInicio, dataFim, horaInicio, horaFim);
		case SEMANAL -> gerarSemanal(sala, dataInicio, dataFim, horaInicio, horaFim, diasSemana);
		case MENSAL -> gerarMensal(sala, dataInicio, dataFim, horaInicio, horaFim);
		};
	}

	private static List<Ocorrencia> gerarDiaria(Sala sala, LocalDate dataInicio, LocalDate dataFim,
			LocalTime horaInicio, LocalTime horaFim) {
		List<Ocorrencia> ocorrencias = new ArrayList<>();
		for (LocalDate dia = dataInicio; !dia.isAfter(dataFim); dia = dia.plusDays(1)) {
			adicionarSeASalaFunciona(ocorrencias, sala, dia, horaInicio, horaFim);
		}
		return ocorrencias;
	}

	private static List<Ocorrencia> gerarSemanal(Sala sala, LocalDate dataInicio, LocalDate dataFim,
			LocalTime horaInicio, LocalTime horaFim, Set<DayOfWeek> diasSemana) {
		List<Ocorrencia> ocorrencias = new ArrayList<>();
		for (LocalDate dia = dataInicio; !dia.isAfter(dataFim); dia = dia.plusDays(1)) {
			if (diasSemana.contains(dia.getDayOfWeek())) {
				adicionarSeASalaFunciona(ocorrencias, sala, dia, horaInicio, horaFim);
			}
		}
		return ocorrencias;
	}

	private static List<Ocorrencia> gerarMensal(Sala sala, LocalDate dataInicio, LocalDate dataFim,
			LocalTime horaInicio, LocalTime horaFim) {
		List<Ocorrencia> ocorrencias = new ArrayList<>();
		for (int meses = 0; !dataInicio.plusMonths(meses).isAfter(dataFim); meses++) {
			adicionarSeASalaFunciona(ocorrencias, sala, dataInicio.plusMonths(meses), horaInicio, horaFim);
		}
		return ocorrencias;
	}

	private static void adicionarSeASalaFunciona(List<Ocorrencia> ocorrencias, Sala sala, LocalDate dia,
			LocalTime horaInicio, LocalTime horaFim) {
		if (sala.getDiasFuncionamento().contains(dia.getDayOfWeek())) {
			ocorrencias.add(new Ocorrencia(noFusoDaSala(sala, dia, horaInicio), noFusoDaSala(sala, dia, horaFim)));
		}
	}

	private static Instant noFusoDaSala(Sala sala, LocalDate dia, LocalTime hora) {
		return dia.atTime(hora).atZone(sala.getFuso()).toInstant();
	}
}
