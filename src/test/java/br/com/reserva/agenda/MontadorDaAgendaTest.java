package br.com.reserva.agenda;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.EnumSet;
import java.util.List;

import org.junit.jupiter.api.Test;

import br.com.reserva.agenda.records.BloqueioNaAgenda;
import br.com.reserva.agenda.records.MarcaDeHora;
import br.com.reserva.agenda.records.ReservaNaAgenda;
import br.com.reserva.bloqueio.Bloqueio;
import br.com.reserva.reserva.Reserva;
import br.com.reserva.reserva.enums.StatusReserva;
import br.com.reserva.sala.Sala;
import br.com.reserva.usuario.Usuario;
import br.com.reserva.usuario.enums.Perfil;

class MontadorDaAgendaTest {

	private static final ZoneId SP = ZoneId.of("America/Sao_Paulo");
	private static final double TOLERANCIA = 0.001;

	private final MontadorDaAgenda montador = montadorAs("2026-12-07T09:00");
	private final Sala sala = sala(LocalTime.of(7, 0), LocalTime.of(20, 0));
	private final Usuario dono = usuario(1L, "Lucas Lisboa", Perfil.COLABORADOR);
	private final Usuario outroColaborador = usuario(2L, "Maria Souza", Perfil.COLABORADOR);
	private final Usuario admin = usuario(3L, "Bruno Admin", Perfil.ADMINISTRADOR);

	private static MontadorDaAgenda montadorAs(String horaLocal) {
		return new MontadorDaAgenda(Clock.fixed(horario(horaLocal), ZoneOffset.UTC));
	}

	private static Instant horario(String local) {
		return LocalDateTime.parse(local).atZone(SP).toInstant();
	}

	private static Sala sala(LocalTime abertura, LocalTime fechamento) {
		Sala s = new Sala("Sala Teste", 10, SP, abertura, fechamento);
		for (DayOfWeek dia : EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY)) {
			s.addDiaFuncionamento(dia);
		}
		return s;
	}

	private static Usuario usuario(Long id, String nome, Perfil perfil) {
		Usuario u = new Usuario(nome, perfil);
		u.setId(id);
		return u;
	}

	private Reserva reserva(String inicioLocal, String fimLocal, StatusReserva status) {
		return new Reserva("Daily", horario(inicioLocal), horario(fimLocal), 3, status, null, sala, dono, null);
	}

	private ReservaNaAgenda vistaPor(Usuario quem, Reserva reserva) {
		return montador.reservas(sala, quem, List.of(reserva)).get(0);
	}

	@Test
	void hojeEhCalculadoNoFusoDaSala() {
		MontadorDaAgenda as23hEmSP = new MontadorDaAgenda(
				Clock.fixed(Instant.parse("2026-12-08T02:00:00Z"), ZoneOffset.UTC));

		assertEquals(LocalDate.of(2026, 12, 7), as23hEmSP.hoje(sala));
	}

	@Test
	void escreveODiaPorExtenso() {
		assertEquals("Segunda-feira, 7 de dezembro de 2026", montador.porExtenso(LocalDate.of(2026, 12, 7)));
	}

	@Test
	void marcaUmaLinhaPorHoraDaAberturaAoFechamento() {
		List<MarcaDeHora> marcas = montador.marcasDeHora(sala);

		assertEquals(13.0, montador.horasAbertas(sala), TOLERANCIA);
		assertEquals(14, marcas.size());
		assertEquals("07:00", marcas.get(0).hora());
		assertEquals(0.0, marcas.get(0).topo(), TOLERANCIA);
		assertEquals("20:00", marcas.get(13).hora());
		assertEquals(100.0, marcas.get(13).topo(), TOLERANCIA);
	}

	@Test
	void salaQueAbreNaMeiaHoraComecaAsMarcasNaHoraCheiaSeguinte() {
		Sala abreAs0730 = sala(LocalTime.of(7, 30), LocalTime.of(20, 0));

		MarcaDeHora primeira = montador.marcasDeHora(abreAs0730).get(0);

		assertEquals("08:00", primeira.hora());
		assertEquals(30 * 100.0 / 750, primeira.topo(), TOLERANCIA);
	}

	@Test
	void ofereceHorariosDe15Em15DentroDoFuncionamento() {
		LocalDate amanha = LocalDate.of(2026, 12, 8);
		List<String> inicios = montador.horariosDeInicio(sala, amanha);
		List<String> fins = montador.horariosDeFim(sala, amanha);

		assertEquals("07:00", inicios.get(0));
		assertEquals("19:45", inicios.get(inicios.size() - 1));
		assertEquals(52, inicios.size());
		assertEquals("07:15", fins.get(0));
		assertEquals("20:00", fins.get(fins.size() - 1));
	}

	@Test
	void hojeOsHorariosComecamNoProximoQuartoDeHora() {
		MontadorDaAgenda as0951 = montadorAs("2026-12-07T09:51");

		assertEquals("10:00", as0951.horariosDeInicio(sala, LocalDate.of(2026, 12, 7)).get(0));
		assertEquals("10:15", as0951.horariosDeFim(sala, LocalDate.of(2026, 12, 7)).get(0));
	}

	@Test
	void hojeNoMinutoExatoOHorarioAtualAindaValePoisNaoEstaNoPassado() {
		assertEquals("09:00", montador.horariosDeInicio(sala, LocalDate.of(2026, 12, 7)).get(0));
	}

	@Test
	void hojeAntesDaAberturaComecaNaAbertura() {
		MontadorDaAgenda as0530 = montadorAs("2026-12-07T05:30");

		assertEquals("07:00", as0530.horariosDeInicio(sala, LocalDate.of(2026, 12, 7)).get(0));
	}

	@Test
	void hojeSemTempoParaUmQuartoDeHoraNaoOfereceHorario() {
		MontadorDaAgenda as1950 = montadorAs("2026-12-07T19:50");

		assertTrue(as1950.horariosDeInicio(sala, LocalDate.of(2026, 12, 7)).isEmpty());
		assertTrue(as1950.horariosDeFim(sala, LocalDate.of(2026, 12, 7)).isEmpty());
	}

	@Test
	void diaPassadoNaoOfereceHorario() {
		assertTrue(montador.horariosDeInicio(sala, LocalDate.of(2026, 12, 4)).isEmpty());
	}

	@Test
	void salaQueFechaNoFimDoDiaNaoDaVoltaNaMeiaNoite() {
		Sala fechaAs2345 = sala(LocalTime.of(22, 0), LocalTime.of(23, 45));

		List<String> fins = montador.horariosDeFim(fechaAs2345, LocalDate.of(2026, 12, 8));
		List<MarcaDeHora> marcas = montador.marcasDeHora(fechaAs2345);

		assertEquals("23:45", fins.get(fins.size() - 1));
		assertEquals(List.of("22:00", "23:00"), marcas.stream().map(MarcaDeHora::hora).toList());
	}

	@Test
	void posicionaAReservaNoHorarioLocalDaSala() {
		ReservaNaAgenda r = vistaPor(dono, reserva("2026-12-08T10:00", "2026-12-08T11:00", StatusReserva.CONFIRMADA));

		assertEquals("10:00 – 11:00", r.horario());
		assertEquals(3 * 100.0 / 13, r.topo(), TOLERANCIA);
		assertEquals(1 * 100.0 / 13, r.altura(), TOLERANCIA);
	}

	@Test
	void traduzOStatusParaATela() {
		ReservaNaAgenda r = vistaPor(dono,
				reserva("2026-12-07T08:00", "2026-12-07T09:00", StatusReserva.NAO_COMPARECEU));

		assertEquals("nao_compareceu", r.status());
		assertEquals("Não compareceu", r.statusTexto());
	}

	@Test
	void canceladaENaoCompareceuSaemDaLinhaDoTempo() {
		assertFalse(vistaPor(dono, reserva("2026-12-08T10:00", "2026-12-08T11:00", StatusReserva.CANCELADA))
				.naLinhaDoTempo());
		assertFalse(vistaPor(dono, reserva("2026-12-07T08:00", "2026-12-07T09:00", StatusReserva.NAO_COMPARECEU))
				.naLinhaDoTempo());
	}

	@Test
	void confirmadaEmUsoEConcluidaFicamNaLinhaDoTempo() {
		assertTrue(vistaPor(dono, reserva("2026-12-08T10:00", "2026-12-08T11:00", StatusReserva.CONFIRMADA))
				.naLinhaDoTempo());
		assertTrue(vistaPor(dono, reserva("2026-12-07T08:30", "2026-12-07T09:30", StatusReserva.EM_USO))
				.naLinhaDoTempo());
		assertTrue(vistaPor(dono, reserva("2026-12-07T07:00", "2026-12-07T08:00", StatusReserva.CONCLUIDA))
				.naLinhaDoTempo());
	}

	@Test
	void marcaComoMinhaSoParaODono() {
		Reserva r = reserva("2026-12-08T10:00", "2026-12-08T11:00", StatusReserva.CONFIRMADA);

		assertTrue(vistaPor(dono, r).minha());
		assertFalse(vistaPor(outroColaborador, r).minha());
	}

	@Test
	void donoEAdminPodemCancelarAntesDoInicio() {
		Reserva futura = reserva("2026-12-08T10:00", "2026-12-08T11:00", StatusReserva.CONFIRMADA);

		assertTrue(vistaPor(dono, futura).podeCancelar());
		assertTrue(vistaPor(admin, futura).podeCancelar());
		assertFalse(vistaPor(outroColaborador, futura).podeCancelar());
	}

	@Test
	void ninguemCancelaReservaQueJaComecouOuNaoEstaConfirmada() {
		Reserva comecandoAgora = reserva("2026-12-07T09:00", "2026-12-07T10:00", StatusReserva.CONFIRMADA);
		Reserva cancelada = reserva("2026-12-08T10:00", "2026-12-08T11:00", StatusReserva.CANCELADA);

		assertFalse(vistaPor(dono, comecandoAgora).podeCancelar());
		assertFalse(vistaPor(admin, comecandoAgora).podeCancelar());
		assertFalse(vistaPor(dono, cancelada).podeCancelar());
	}

	@Test
	void checkinApareceSoParaODonoDentroDaJanela() {
		Reserva comecouAs9 = reserva("2026-12-07T09:00", "2026-12-07T10:00", StatusReserva.CONFIRMADA);

		assertTrue(vistaPor(dono, comecouAs9).podeFazerCheckin());
		assertFalse(vistaPor(outroColaborador, comecouAs9).podeFazerCheckin());
		assertFalse(vistaPor(admin, comecouAs9).podeFazerCheckin());
	}

	@Test
	void checkinRespeitaAsFronteirasDaJanela() {
		Reserva comecouAs9 = reserva("2026-12-07T09:00", "2026-12-07T10:00", StatusReserva.CONFIRMADA);

		assertFalse(checkinVisivelAs("2026-12-07T08:59:59", comecouAs9));
		assertTrue(checkinVisivelAs("2026-12-07T09:15:59", comecouAs9));
		assertFalse(checkinVisivelAs("2026-12-07T09:16", comecouAs9));
	}

	private boolean checkinVisivelAs(String horaLocal, Reserva reserva) {
		return montadorAs(horaLocal).reservas(sala, dono, List.of(reserva)).get(0).podeFazerCheckin();
	}

	@Test
	void posicionaBloqueioDentroDoDia() {
		Bloqueio b = new Bloqueio(horario("2026-12-08T10:00"), horario("2026-12-08T12:00"), "Pintura", sala);

		BloqueioNaAgenda vista = montador.bloqueios(sala, LocalDate.of(2026, 12, 8), List.of(b)).get(0);

		assertEquals("Pintura", vista.motivo());
		assertEquals("10:00 – 12:00", vista.horario());
		assertEquals(3 * 100.0 / 13, vista.topo(), TOLERANCIA);
		assertEquals(2 * 100.0 / 13, vista.altura(), TOLERANCIA);
	}

	@Test
	void bloqueioDeVariosDiasOcupaODiaInteiro() {
		Bloqueio b = new Bloqueio(horario("2026-12-07T15:00"), horario("2026-12-10T12:00"), "Reforma", sala);

		BloqueioNaAgenda vista = montador.bloqueios(sala, LocalDate.of(2026, 12, 8), List.of(b)).get(0);

		assertEquals("00:00 – 23:59", vista.horario());
		assertEquals(0.0, vista.topo(), TOLERANCIA);
		assertEquals(100.0, vista.altura(), TOLERANCIA);
	}

	@Test
	void bloqueioSoPodeSerExcluidoAteTerminar() {
		Bloqueio emAndamento = new Bloqueio(horario("2026-12-07T08:00"), horario("2026-12-07T10:00"), "Pintura", sala);
		Bloqueio terminado = new Bloqueio(horario("2026-12-07T07:00"), horario("2026-12-07T09:00"), "Limpeza", sala);

		List<BloqueioNaAgenda> vistas = montador.bloqueios(sala, LocalDate.of(2026, 12, 7),
				List.of(emAndamento, terminado));

		assertTrue(vistas.get(0).podeExcluir());
		assertFalse(vistas.get(1).podeExcluir());
	}

	@Test
	void linhaDoAgoraSoApareceHojeEDentroDoHorario() {
		LocalDate hoje = LocalDate.of(2026, 12, 7);

		assertEquals(2 * 100.0 / 13, montador.posicaoDoAgora(sala, hoje), TOLERANCIA);
		assertNull(montador.posicaoDoAgora(sala, hoje.plusDays(1)));
		assertNull(montadorAs("2026-12-07T21:00").posicaoDoAgora(sala, hoje));
	}
}
