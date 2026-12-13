package br.com.reserva.reserva;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZonedDateTime;

import br.com.reserva.comum.RegraNegocioException;
import br.com.reserva.sala.Sala;

/*
 * Regras RN03–RN06 de UMA reserva, sem banco: horário em múltiplos de 15,
 * duração, passado/antecedência, funcionamento da sala (no fuso dela) e
 * capacidade. Usada ao reservar, editar, montar séries e buscar salas.
 *
 * Lança RegraNegocioException com a mensagem da primeira regra quebrada.
 */
public class RegrasDeReserva {
	private static final Duration ANTECEDENCIA_MAXIMA = Duration.ofDays(60);
	private static final Duration DURACAO_MINIMA = Duration.ofMinutes(15);
	private static final Duration DURACAO_MAXIMA = Duration.ofHours(4);

	private final Clock clock;

	public RegrasDeReserva(Clock clock) {
		this.clock = clock;
	}

	public void validar(Reserva reserva) {
		Sala sala = reserva.getSala();
		Instant inicio = reserva.getInicioUtc();
		Instant fim = reserva.getFimUtc();

		if (!reserva.intervalo().fimDepoisDoInicio()) {
			throw new RegraNegocioException("O fim da reserva deve ser depois do inicio.");
		}

		ZonedDateTime inicioLocal = sala.local(inicio);
		ZonedDateTime fimLocal = sala.local(fim);

		// RN03
		if (!emMultiploDe15(inicioLocal) || !emMultiploDe15(fimLocal)) {
			throw new RegraNegocioException("Os horários devem ser múltiplos de 15 minutos (ex.: 00, 15, 30, 45).");
		}

		Duration duracao = reserva.intervalo().duracao();
		if (duracao.compareTo(DURACAO_MINIMA) < 0 || duracao.compareTo(DURACAO_MAXIMA) > 0) {
			throw new RegraNegocioException("A duração deve ser de no mínimo 15 minutos e no máximo 4 horas.");
		}

		// RN05
		Instant agora = clock.instant();
		if (inicio.isBefore(agora)) {
			throw new RegraNegocioException("Não é possível fazer reservas no passado.");
		}

		if (inicio.isAfter(agora.plus(ANTECEDENCIA_MAXIMA))) {
			throw new RegraNegocioException("A antecedência máxima para reserva é de 60 dias.");
		}

		// RN04, sempre no fuso da sala
		if (!sala.funcionaEm(inicioLocal.toLocalDate())) {
			throw new RegraNegocioException("A sala não funciona neste dia da semana.");
		}

		if (!inicioLocal.toLocalDate().equals(fimLocal.toLocalDate())) {
			throw new RegraNegocioException("A reserva deve iniciar e terminar no mesmo dia.");
		}

		LocalTime horaDeInicio = inicioLocal.toLocalTime();
		LocalTime horaDeFim = fimLocal.toLocalTime();
		if (horaDeInicio.isBefore(sala.getAbertura()) || horaDeFim.isAfter(sala.getFechamento())) {
			throw new RegraNegocioException("Horário fora do funcionamento da sala (" + sala.getAbertura() + " às "
					+ sala.getFechamento() + ").");
		}

		// RN06
		Integer participantes = reserva.getParticipantes();
		if (participantes == null || participantes <= 0) {
			throw new RegraNegocioException("A reserva deve possuir pelo menos 1 participante.");
		}

		if (participantes > sala.getCapacidade()) {
			throw new RegraNegocioException("O número de participantes excede a capacidade da sala.");
		}
	}

	private boolean emMultiploDe15(ZonedDateTime horario) {
		return horario.getMinute() % 15 == 0 && horario.getSecond() == 0 && horario.getNano() == 0;
	}
}
