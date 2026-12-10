package br.com.reserva.servlet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.Test;

import br.com.reserva.model.Perfil;
import br.com.reserva.model.Reserva;
import br.com.reserva.model.Sala;
import br.com.reserva.model.SerieReserva;
import br.com.reserva.model.StatusReserva;
import br.com.reserva.model.TipoRecorrencia;
import br.com.reserva.model.Usuario;
import br.com.reserva.servlet.view.MinhaReserva;
import br.com.reserva.servlet.view.ReservaEmEdicao;

class MontadorDeMinhasReservasTest {

	private static final ZoneId SP = ZoneId.of("America/Sao_Paulo");

	private final MontadorDeMinhasReservas montador = new MontadorDeMinhasReservas(
			Clock.fixed(horario("2026-12-07T09:00"), ZoneOffset.UTC));
	private final Sala sala = new Sala("Sala Aurora", 10, SP, LocalTime.of(7, 0), LocalTime.of(20, 0));
	private final Usuario dono = new Usuario("Lucas Lisboa", Perfil.COLABORADOR);

	private static Instant horario(String local) {
		return LocalDateTime.parse(local).atZone(SP).toInstant();
	}

	private Reserva reserva(Long id, String inicioLocal, String fimLocal, StatusReserva status) {
		Reserva r = new Reserva("Daily", horario(inicioLocal), horario(fimLocal), 3, status, null, sala, dono, null);
		r.setId(id);
		return r;
	}

	private MinhaReserva montarUma(Reserva r) {
		return montador.montar(List.of(r)).get(0);
	}

	@Test
	void mostraDiaEHorarioNoFusoDaSala() {
		MinhaReserva m = montarUma(reserva(1L, "2026-12-08T10:00", "2026-12-08T11:30", StatusReserva.CONFIRMADA));

		assertEquals("Terça-feira, 08/12", m.dia());
		assertEquals("2026-12-08", m.diaIso());
		assertEquals("10:00 – 11:30", m.horario());
		assertEquals("Sala Aurora", m.sala());
		assertEquals("Confirmada", m.statusTexto());
	}

	@Test
	void confirmadaFuturaPodeSerAlteradaMasNaoFazCheckin() {
		MinhaReserva m = montarUma(reserva(1L, "2026-12-07T10:00", "2026-12-07T11:00", StatusReserva.CONFIRMADA));

		assertTrue(m.podeAlterar());
		assertFalse(m.podeFazerCheckin());
	}

	@Test
	void confirmadaQueComecouFazCheckinMasNaoPodeSerAlterada() {
		MinhaReserva m = montarUma(reserva(1L, "2026-12-07T08:50", "2026-12-07T09:50", StatusReserva.CONFIRMADA));

		assertFalse(m.podeAlterar());
		assertTrue(m.podeFazerCheckin());
	}

	@Test
	void checkinFechaDepoisDoMinuto15() {
		MinhaReserva m = montarUma(reserva(1L, "2026-12-07T08:44", "2026-12-07T09:44", StatusReserva.CONFIRMADA));

		assertFalse(m.podeFazerCheckin());
	}

	@Test
	void emUsoNaoTemAcoes() {
		MinhaReserva m = montarUma(reserva(1L, "2026-12-07T08:30", "2026-12-07T09:30", StatusReserva.EM_USO));

		assertFalse(m.podeAlterar());
		assertFalse(m.podeFazerCheckin());
	}

	@Test
	void indicaQuandoAReservaEhDeSerie() {
		Reserva r = reserva(1L, "2026-12-08T10:00", "2026-12-08T11:00", StatusReserva.CONFIRMADA);
		r.setSerie(new SerieReserva(TipoRecorrencia.SEMANAL, LocalDate.parse("2026-12-31"), dono));

		assertTrue(montarUma(r).deSerie());
	}

	@Test
	void emEdicaoTrazOsValoresAtuaisNoFusoDaSala() {
		Reserva r = reserva(7L, "2026-12-08T10:00", "2026-12-08T11:30", StatusReserva.CONFIRMADA);

		ReservaEmEdicao e = montador.emEdicao(List.of(r), 7L).orElseThrow();

		assertEquals("2026-12-08", e.diaIso());
		assertEquals("10:00", e.inicio());
		assertEquals("11:30", e.fim());
	}

	@Test
	void emEdicaoRecusaReservaQueJaComecouOuNaoEstaNaLista() {
		Reserva comecou = reserva(7L, "2026-12-07T08:50", "2026-12-07T09:50", StatusReserva.CONFIRMADA);

		assertTrue(montador.emEdicao(List.of(comecou), 7L).isEmpty());
		assertTrue(montador.emEdicao(List.of(comecou), 99L).isEmpty());
	}

	@Test
	void horariosVaoDe15Em15DasSeisAte2345() {
		List<String> horarios = montador.horarios();

		assertEquals("06:00", horarios.get(0));
		assertEquals("06:15", horarios.get(1));
		assertEquals("23:45", horarios.get(horarios.size() - 1));
		assertEquals(72, horarios.size());
	}
}
