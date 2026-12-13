package br.com.reserva.minhasreservas;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import br.com.reserva.reserva.Reserva;

public class MontadorDeMinhasReservas {

	private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");
	private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("EEEE, dd/MM", PT_BR);
	private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");
	private static final LocalTime PRIMEIRO_HORARIO = LocalTime.of(6, 0);
	private static final LocalTime ULTIMO_HORARIO = LocalTime.of(23, 45);

	private final Clock clock;

	public MontadorDeMinhasReservas(Clock clock) {
		this.clock = clock;
	}

	public Instant agora() {
		return clock.instant();
	}

	public List<MinhaReserva> montar(List<Reserva> reservas) {
		Instant agora = clock.instant();
		List<MinhaReserva> lista = new ArrayList<>();
		for (Reserva r : reservas) {
			ZonedDateTime inicio = r.getSala().local(r.getInicioUtc());
			ZonedDateTime fim = r.getSala().local(r.getFimUtc());

			lista.add(new MinhaReserva(r.getId(), r.getTitulo(), r.getSala().getId(), r.getSala().getNome(),
					diaComInicialMaiuscula(inicio), inicio.toLocalDate().toString(),
					HORA.format(inicio) + " – " + HORA.format(fim), r.getStatus().name().toLowerCase(),
					r.getStatus().getDescricao(), r.deSerie(), r.podeSerAlterada(agora), r.aguardandoCheckin(agora)));
		}
		return lista;
	}

	public Optional<ReservaEmEdicao> emEdicao(List<Reserva> proximas, Long reservaId) {
		Instant agora = clock.instant();
		return proximas.stream().filter(r -> r.getId().equals(reservaId)).filter(r -> r.podeSerAlterada(agora))
				.findFirst().map(r -> {
					ZonedDateTime inicio = r.getSala().local(r.getInicioUtc());
					ZonedDateTime fim = r.getSala().local(r.getFimUtc());
					return new ReservaEmEdicao(r.getId(), r.getTitulo(), r.getSala().getId(), r.getSala().getNome(),
							diaComInicialMaiuscula(inicio), inicio.toLocalDate().toString(), HORA.format(inicio),
							HORA.format(fim), r.deSerie());
				});
	}

	public List<String> horarios() {
		List<String> horarios = new ArrayList<>();
		for (LocalTime h = PRIMEIRO_HORARIO; !h.isAfter(ULTIMO_HORARIO); h = h.plusMinutes(15)) {
			horarios.add(HORA.format(h));
			if (h.equals(ULTIMO_HORARIO)) {
				break;
			}
		}
		return horarios;
	}

	private String diaComInicialMaiuscula(ZonedDateTime inicio) {
		String texto = DIA.format(inicio);
		return texto.substring(0, 1).toUpperCase(PT_BR) + texto.substring(1);
	}
}
