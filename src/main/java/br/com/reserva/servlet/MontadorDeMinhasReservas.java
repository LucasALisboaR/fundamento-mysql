package br.com.reserva.servlet;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import br.com.reserva.model.Reserva;
import br.com.reserva.model.StatusReserva;
import br.com.reserva.service.ReservaService;
import br.com.reserva.servlet.view.MinhaReserva;
import br.com.reserva.servlet.view.ReservaEmEdicao;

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
			ZonedDateTime inicio = r.getInicioUtc().atZone(r.getSala().getFuso());
			ZonedDateTime fim = r.getFimUtc().atZone(r.getSala().getFuso());
			boolean confirmada = r.getStatus() == StatusReserva.CONFIRMADA;
			boolean podeFazerCheckin = confirmada && !agora.isBefore(r.getInicioUtc())
					&& agora.isBefore(r.getInicioUtc().plus(ReservaService.LIMITE_CHECKIN));

			lista.add(new MinhaReserva(r.getId(), r.getTitulo(), r.getSala().getId(), r.getSala().getNome(),
					diaComInicialMaiuscula(inicio), inicio.toLocalDate().toString(),
					HORA.format(inicio) + " – " + HORA.format(fim), r.getStatus().name().toLowerCase(),
					MontadorDaAgenda.textoDoStatus(r.getStatus()), r.getSerie() != null, podeAlterar(r, agora),
					podeFazerCheckin));
		}
		return lista;
	}

	public Optional<ReservaEmEdicao> emEdicao(List<Reserva> proximas, Long reservaId) {
		Instant agora = clock.instant();
		return proximas.stream().filter(r -> r.getId().equals(reservaId)).filter(r -> podeAlterar(r, agora))
				.findFirst().map(r -> {
					ZonedDateTime inicio = r.getInicioUtc().atZone(r.getSala().getFuso());
					ZonedDateTime fim = r.getFimUtc().atZone(r.getSala().getFuso());
					return new ReservaEmEdicao(r.getId(), r.getTitulo(), r.getSala().getId(), r.getSala().getNome(),
							diaComInicialMaiuscula(inicio), inicio.toLocalDate().toString(), HORA.format(inicio),
							HORA.format(fim), r.getSerie() != null);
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

	private boolean podeAlterar(Reserva r, Instant agora) {
		return r.getStatus() == StatusReserva.CONFIRMADA && r.getInicioUtc().isAfter(agora);
	}

	private String diaComInicialMaiuscula(ZonedDateTime inicio) {
		String texto = DIA.format(inicio);
		return texto.substring(0, 1).toUpperCase(PT_BR) + texto.substring(1);
	}
}
