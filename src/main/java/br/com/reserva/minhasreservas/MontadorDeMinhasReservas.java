package br.com.reserva.minhasreservas;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import br.com.reserva.comum.web.Formatos;
import br.com.reserva.reserva.Reserva;

public class MontadorDeMinhasReservas {

	private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("EEEE, dd/MM", Formatos.PT_BR);
	private static final LocalTime PRIMEIRO_HORARIO = LocalTime.of(6, 0);
	private static final LocalTime ULTIMO_HORARIO = LocalTime.of(23, 45);

	private final Clock clock;

	public MontadorDeMinhasReservas(Clock clock) {
		this.clock = clock;
	}

	public List<MinhaReserva> montar(List<Reserva> reservas) {
		Instant agora = clock.instant();
		List<MinhaReserva> lista = new ArrayList<>();
		for (Reserva r : reservas) {
			ZonedDateTime inicio = r.getSala().local(r.getInicioUtc());
			ZonedDateTime fim = r.getSala().local(r.getFimUtc());

			lista.add(new MinhaReserva(r.getId(), r.getTitulo(), r.getSala().getId(), r.getSala().getNome(),
					diaComInicialMaiuscula(inicio), inicio.toLocalDate().toString(),
					Formatos.horario(inicio, fim), r.getStatus().name().toLowerCase(),
					r.getStatus().getDescricao(), r.deSerie(), r.podeSerAlterada(agora), r.aguardandoCheckin(agora)));
		}
		return lista;
	}

	/** Valores atuais da reserva, no fuso da sala, para o formulário de edição. */
	public ReservaEmEdicao emEdicao(Reserva r) {
		ZonedDateTime inicio = r.getSala().local(r.getInicioUtc());
		ZonedDateTime fim = r.getSala().local(r.getFimUtc());
		return new ReservaEmEdicao(r.getId(), r.getTitulo(), r.getSala().getId(), r.getSala().getNome(),
				diaComInicialMaiuscula(inicio), inicio.toLocalDate().toString(), Formatos.HORA.format(inicio),
				Formatos.HORA.format(fim), r.deSerie());
	}

	public List<String> horarios() {
		return Formatos.horariosDe15Em15(PRIMEIRO_HORARIO, ULTIMO_HORARIO);
	}

	private String diaComInicialMaiuscula(ZonedDateTime inicio) {
		String texto = DIA.format(inicio);
		return texto.substring(0, 1).toUpperCase(Formatos.PT_BR) + texto.substring(1);
	}
}
