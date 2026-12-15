package br.com.reserva.agenda;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;

import br.com.reserva.agenda.records.BloqueioNaAgenda;
import br.com.reserva.agenda.records.MarcaDeHora;
import br.com.reserva.agenda.records.ReservaNaAgenda;
import br.com.reserva.bloqueio.Bloqueio;
import br.com.reserva.comum.web.Formatos;
import br.com.reserva.reserva.Reserva;
import br.com.reserva.sala.Sala;
import br.com.reserva.usuario.Usuario;

public class MontadorDaAgenda {

	private static final DateTimeFormatter DATA_POR_EXTENSO = DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy",
			Formatos.PT_BR);
	private static final Duration INTERVALO = Duration.ofMinutes(15);

	private final Clock clock;

	public MontadorDaAgenda(Clock clock) {
		this.clock = clock;
	}

	public LocalDate hoje(Sala sala) {
		return sala.hoje(clock);
	}

	public String porExtenso(LocalDate dia) {
		String semana = dia.getDayOfWeek().getDisplayName(TextStyle.FULL, Formatos.PT_BR);
		return semana.substring(0, 1).toUpperCase() + semana.substring(1) + ", " + dia.format(DATA_POR_EXTENSO);
	}

	public double horasAbertas(Sala sala) {
		return minutosAbertos(sala) / 60.0;
	}

	public List<MarcaDeHora> marcasDeHora(Sala sala) {
		List<MarcaDeHora> marcas = new ArrayList<>();
		LocalTime hora = sala.getAbertura().withMinute(0);
		if (hora.isBefore(sala.getAbertura())) {
			hora = hora.plusHours(1);
		}
		while (!hora.isAfter(sala.getFechamento())) {
			marcas.add(new MarcaDeHora(hora.format(Formatos.HORA), percentual(sala, hora)));
			if (hora.getHour() == 23) {
				break;
			}
			hora = hora.plusHours(1);
		}
		return marcas;
	}

	public List<String> horariosDeInicio(Sala sala, LocalDate dia) {
		LocalTime primeiro = primeiroInicioPossivel(sala, dia);
		return primeiro == null ? List.of()
				: Formatos.horariosDe15Em15(primeiro, sala.getFechamento().minus(INTERVALO));
	}

	public List<String> horariosDeFim(Sala sala, LocalDate dia) {
		LocalTime primeiro = primeiroInicioPossivel(sala, dia);
		return primeiro == null ? List.of() : Formatos.horariosDe15Em15(primeiro.plus(INTERVALO), sala.getFechamento());
	}

	private LocalTime primeiroInicioPossivel(Sala sala, LocalDate dia) {
		LocalDate hoje = hoje(sala);
		if (dia.isBefore(hoje)) {
			return null;
		}
		LocalTime primeiro = sala.getAbertura();
		if (dia.equals(hoje)) {
			LocalTime agora = sala.local(clock.instant()).toLocalTime();
			long segundosPorIntervalo = INTERVALO.toSeconds();
			long arredondado = (agora.toSecondOfDay() + segundosPorIntervalo - 1) / segundosPorIntervalo
					* segundosPorIntervalo;
			if (arredondado >= LocalTime.MAX.toSecondOfDay()) {
				return null;
			}
			LocalTime proximo = LocalTime.ofSecondOfDay(arredondado);
			if (proximo.isAfter(primeiro)) {
				primeiro = proximo;
			}
		}
		boolean cabeUmIntervalo = !primeiro.plus(INTERVALO).isAfter(sala.getFechamento())
				&& primeiro.isBefore(sala.getFechamento());
		return cabeUmIntervalo ? primeiro : null;
	}

	public List<ReservaNaAgenda> reservas(Sala sala, Usuario usuario, List<Reserva> reservasDoDia) {
		Instant agora = clock.instant();
		List<ReservaNaAgenda> lista = new ArrayList<>();
		for (Reserva r : reservasDoDia) {
			LocalTime inicio = sala.local(r.getInicioUtc()).toLocalTime();
			LocalTime fim = sala.local(r.getFimUtc()).toLocalTime();
			boolean minha = r.ehDe(usuario);
			double topo = percentual(sala, inicio);

			lista.add(new ReservaNaAgenda(r.getId(), r.getTitulo(), r.getUsuario().getNome(), r.getParticipantes(),
					Formatos.HORA.format(inicio) + " – " + Formatos.HORA.format(fim),
					r.getStatus().name().toLowerCase(), r.getStatus().getDescricao(), r.getStatus().ocupaHorario(),
					topo, percentual(sala, fim) - topo, minha, r.podeSerCanceladaPor(usuario, agora),
					minha && r.aguardandoCheckin(agora)));
		}
		return lista;
	}

	public List<BloqueioNaAgenda> bloqueios(Sala sala, LocalDate dia, List<Bloqueio> bloqueiosDoDia) {
		List<BloqueioNaAgenda> lista = new ArrayList<>();
		Instant agora = clock.instant();
		for (Bloqueio b : bloqueiosDoDia) {
			ZonedDateTime inicioLocal = sala.local(b.getInicioUtc());
			ZonedDateTime fimLocal = sala.local(b.getFimUtc());
			LocalTime inicio = inicioLocal.toLocalDate().isBefore(dia) ? LocalTime.MIN : inicioLocal.toLocalTime();
			LocalTime fim = fimLocal.toLocalDate().isAfter(dia) ? LocalTime.MAX : fimLocal.toLocalTime();
			double topo = percentual(sala, inicio);
			lista.add(new BloqueioNaAgenda(b.getId(), b.getMotivo(),
					Formatos.HORA.format(inicio) + " – " + Formatos.HORA.format(fim), topo,
					percentual(sala, fim) - topo, b.getFimUtc().isAfter(agora)));
		}
		return lista;
	}

	public Double posicaoDoAgora(Sala sala, LocalDate dia) {
		if (!dia.equals(hoje(sala))) {
			return null;
		}
		LocalTime agora = sala.local(clock.instant()).toLocalTime();
		boolean dentroDoHorario = !agora.isBefore(sala.getAbertura()) && agora.isBefore(sala.getFechamento());
		return dentroDoHorario ? percentual(sala, agora) : null;
	}

	private long minutosAbertos(Sala sala) {
		return Duration.between(sala.getAbertura(), sala.getFechamento()).toMinutes();
	}

	private double percentual(Sala sala, LocalTime hora) {
		LocalTime limitada = hora.isBefore(sala.getAbertura()) ? sala.getAbertura()
				: hora.isAfter(sala.getFechamento()) ? sala.getFechamento() : hora;
		return Duration.between(sala.getAbertura(), limitada).toMinutes() * 100.0 / minutosAbertos(sala);
	}

}
