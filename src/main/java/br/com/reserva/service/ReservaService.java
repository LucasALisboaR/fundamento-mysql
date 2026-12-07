package br.com.reserva.service;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

import br.com.reserva.model.Reserva;
import br.com.reserva.model.Sala;

public class ReservaService {
	private static final Duration ANTECEDENCIA_MAXIMA_DURATION = Duration.ofDays(60);
	private static final Duration DURACAO_MINIMA = Duration.ofMinutes(15);
	private static final Duration DURACAO_MAXIMA = Duration.ofHours(4);
	private final Clock clock;

	public ReservaService(Clock clock) {
		this.clock = clock;
	}

	public void validar(Reserva reserva) {
		Sala sala = reserva.getSala();
		Instant inicio = reserva.getInicioUtc();
		Instant fim = reserva.getFimUtc();
		ZoneId fusoSala = sala.getFuso();

		if (!fim.isAfter(inicio)) {
			throw new RegraNegocioException("O fim da reserva deve ser depois do inicio.");
		}

		if (!emMultiploDe15(inicio, fusoSala) || !emMultiploDe15(fim, fusoSala)) {
			throw new RegraNegocioException("Os horários devem ser múltiplos de 15 minutos (ex.: 00, 15, 30, 45).");
		}

		Duration duracao = Duration.between(inicio, fim);
		if (duracao.compareTo(DURACAO_MINIMA) < 0 || duracao.compareTo(DURACAO_MAXIMA) > 0) {
			throw new RegraNegocioException("A duração deve ser de no mínimo 15 minutos e no máximo 4 horas.");
		}

		Instant agora = clock.instant();
		if (inicio.isBefore(agora)) {
			throw new RegraNegocioException("Não é possível fazer reservas no passado.");
		}

		Instant limiteMaximo = agora.plus(ANTECEDENCIA_MAXIMA_DURATION);
		if (inicio.isAfter(limiteMaximo)) {
			throw new RegraNegocioException("A antecedência máxima para reserva é de 60 dias.");
		}

		ZonedDateTime inicioLocal = inicio.atZone(fusoSala);
		ZonedDateTime fimLocal = fim.atZone(fusoSala);
		DayOfWeek diaDasemana = inicioLocal.getDayOfWeek();
		if (!sala.getDiasFuncionamento().contains(diaDasemana)) {
			throw new RegraNegocioException("A sala não funciona neste dia da semana.");
		}

		if (!inicioLocal.toLocalDate().equals(fimLocal.toLocalDate())) {
			throw new RegraNegocioException("A reserva deve iniciar e terminar no mesmo dia.");
		}

		LocalTime horaDeInicioLocal = inicioLocal.toLocalTime();
		LocalTime horaDeFimLocal = fimLocal.toLocalTime();
		if (horaDeInicioLocal.isBefore(sala.getAbertura()) || horaDeFimLocal.isAfter(sala.getFechamento())) {
			throw new RegraNegocioException("Horário fora do funcionamento da sala (" + sala.getAbertura() + " às "
					+ sala.getFechamento() + ").");
		}

		Integer participantes = reserva.getParticipantes();
		boolean temParticipante = participantes != null && participantes > 0;
		if (!temParticipante) {
			throw new RegraNegocioException("A reserva deve possuir pelo menos 1 participante.");
		}
		
		if (participantes > sala.getCapacidade()) {
			throw new RegraNegocioException("O número de participantes execede a capacidade da sala.");
		}
	}

	private boolean emMultiploDe15(Instant instante, ZoneId fusoSala) {
		ZonedDateTime zdt = instante.atZone(fusoSala);
		return zdt.getMinute() % 15 == 0 && zdt.getSecond() == 0 && zdt.getNano() == 0;
	}
}
