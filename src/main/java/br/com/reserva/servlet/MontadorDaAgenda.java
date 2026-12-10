package br.com.reserva.servlet;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import br.com.reserva.model.Bloqueio;
import br.com.reserva.model.Perfil;
import br.com.reserva.model.Reserva;
import br.com.reserva.model.Sala;
import br.com.reserva.model.StatusReserva;
import br.com.reserva.model.Usuario;
import br.com.reserva.service.ReservaService;
import br.com.reserva.servlet.view.BloqueioNaAgenda;
import br.com.reserva.servlet.view.MarcaDeHora;
import br.com.reserva.servlet.view.ReservaNaAgenda;

public class MontadorDaAgenda {

	private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");
	private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");
	private static final DateTimeFormatter DATA_POR_EXTENSO = DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy",
			PT_BR);
	private static final Duration INTERVALO = Duration.ofMinutes(15);
	private static final LocalTime ULTIMO_QUARTO_DE_HORA = LocalTime.of(23, 45);

	private final Clock clock;

	public MontadorDaAgenda(Clock clock) {
		this.clock = clock;
	}

	public LocalDate hoje(Sala sala) {
		return LocalDate.now(clock.withZone(sala.getFuso()));
	}

	public String porExtenso(LocalDate dia) {
		String semana = dia.getDayOfWeek().getDisplayName(TextStyle.FULL, PT_BR);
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
			marcas.add(new MarcaDeHora(hora.format(HORA), percentual(sala, hora)));
			if (hora.getHour() == 23) {
				break;
			}
			hora = hora.plusHours(1);
		}
		return marcas;
	}

	public List<String> horariosDeInicio(Sala sala, LocalDate dia) {
		LocalTime primeiro = primeiroInicioPossivel(sala, dia);
		return primeiro == null ? List.of() : horarios(primeiro, sala.getFechamento().minus(INTERVALO));
	}

	public List<String> horariosDeFim(Sala sala, LocalDate dia) {
		LocalTime primeiro = primeiroInicioPossivel(sala, dia);
		return primeiro == null ? List.of() : horarios(primeiro.plus(INTERVALO), sala.getFechamento());
	}

	private LocalTime primeiroInicioPossivel(Sala sala, LocalDate dia) {
		LocalDate hoje = hoje(sala);
		if (dia.isBefore(hoje)) {
			return null;
		}
		LocalTime primeiro = sala.getAbertura();
		if (dia.equals(hoje)) {
			LocalTime agora = clock.instant().atZone(sala.getFuso()).toLocalTime();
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
			LocalTime inicio = r.getInicioUtc().atZone(sala.getFuso()).toLocalTime();
			LocalTime fim = r.getFimUtc().atZone(sala.getFuso()).toLocalTime();
			boolean minha = r.getUsuario().getId().equals(usuario.getId());
			boolean confirmada = r.getStatus() == StatusReserva.CONFIRMADA;
			boolean ocupaHorario = r.getStatus() != StatusReserva.CANCELADA
					&& r.getStatus() != StatusReserva.NAO_COMPARECEU;
			boolean podeCancelar = confirmada && r.getInicioUtc().isAfter(agora)
					&& (minha || usuario.getPerfil() == Perfil.ADMINISTRADOR);
			boolean podeFazerCheckin = minha && confirmada && !agora.isBefore(r.getInicioUtc())
					&& agora.isBefore(r.getInicioUtc().plus(ReservaService.LIMITE_CHECKIN));
			double topo = percentual(sala, inicio);

			lista.add(new ReservaNaAgenda(r.getId(), r.getTitulo(), r.getUsuario().getNome(), r.getParticipantes(),
					inicio.format(HORA) + " – " + fim.format(HORA), r.getStatus().name().toLowerCase(),
					textoDoStatus(r.getStatus()), ocupaHorario, topo, percentual(sala, fim) - topo, minha,
					podeCancelar, podeFazerCheckin));
		}
		return lista;
	}

	public List<BloqueioNaAgenda> bloqueios(Sala sala, LocalDate dia, List<Bloqueio> bloqueiosDoDia) {
		List<BloqueioNaAgenda> lista = new ArrayList<>();
		for (Bloqueio b : bloqueiosDoDia) {
			LocalTime inicio = b.getInicioUtc().atZone(sala.getFuso()).toLocalDate().isBefore(dia) ? LocalTime.MIN
					: b.getInicioUtc().atZone(sala.getFuso()).toLocalTime();
			LocalTime fim = b.getFimUtc().atZone(sala.getFuso()).toLocalDate().isAfter(dia) ? LocalTime.MAX
					: b.getFimUtc().atZone(sala.getFuso()).toLocalTime();
			double topo = percentual(sala, inicio);
			lista.add(new BloqueioNaAgenda(b.getMotivo(), inicio.format(HORA) + " – " + fim.format(HORA), topo,
					percentual(sala, fim) - topo));
		}
		return lista;
	}

	public Double posicaoDoAgora(Sala sala, LocalDate dia) {
		if (!dia.equals(hoje(sala))) {
			return null;
		}
		LocalTime agora = clock.instant().atZone(sala.getFuso()).toLocalTime();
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

	private List<String> horarios(LocalTime primeiro, LocalTime ultimo) {
		List<String> horarios = new ArrayList<>();
		for (LocalTime h = primeiro; !h.isAfter(ultimo); h = h.plus(INTERVALO)) {
			horarios.add(h.format(HORA));
			if (h.equals(ULTIMO_QUARTO_DE_HORA)) {
				break;
			}
		}
		return horarios;
	}

	static String textoDoStatus(StatusReserva status) {
		return switch (status) {
		case CONFIRMADA -> "Confirmada";
		case EM_USO -> "Em uso";
		case CONCLUIDA -> "Concluída";
		case CANCELADA -> "Cancelada";
		case NAO_COMPARECEU -> "Não compareceu";
		};
	}
}
