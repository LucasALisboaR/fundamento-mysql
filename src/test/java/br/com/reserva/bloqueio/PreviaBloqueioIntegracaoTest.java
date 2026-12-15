package br.com.reserva.bloqueio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import br.com.reserva.comum.ReservaIntegracaoBase;
import br.com.reserva.reserva.Reserva;
import br.com.reserva.reserva.enums.StatusReserva;
import br.com.reserva.sala.Sala;

class PreviaBloqueioIntegracaoTest extends ReservaIntegracaoBase {

	private List<Reserva> afetadasEntre10e12() {
		return bloqueioService.listarReservasAfetadas(sala.getId(), horario("2026-12-08T10:00"),
				horario("2026-12-08T12:00"));
	}

	private List<Long> idsAfetadosEntre10e12() {
		return afetadasEntre10e12().stream().map(Reserva::getId).toList();
	}

	@Test
	void listaConfirmadaDentroDoPeriodo() {
		Reserva r = gravar(reserva("2026-12-08T10:30", "2026-12-08T11:30"));

		assertEquals(List.of(r.getId()), idsAfetadosEntre10e12());
	}

	@Test
	void listaConfirmadaQueComecaAntesETerminaDentro() {
		Reserva r = gravar(reserva("2026-12-08T09:00", "2026-12-08T11:00"));

		assertEquals(List.of(r.getId()), idsAfetadosEntre10e12());
	}

	@Test
	void listaConfirmadaQueComecaDentroETerminaDepois() {
		Reserva r = gravar(reserva("2026-12-08T11:30", "2026-12-08T13:00"));

		assertEquals(List.of(r.getId()), idsAfetadosEntre10e12());
	}

	@Test
	void listaConfirmadaQueEnvolveOPeriodoInteiro() {
		Reserva r = gravar(reserva("2026-12-08T09:00", "2026-12-08T13:00"));

		assertEquals(List.of(r.getId()), idsAfetadosEntre10e12());
	}

	@Test
	void listaEmOrdemCronologica() {
		Reserva dasOnze = gravar(reserva("2026-12-08T11:00", "2026-12-08T12:00"));
		Reserva dasDez = gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));

		assertEquals(List.of(dasDez.getId(), dasOnze.getId()), idsAfetadosEntre10e12());
	}

	@Test
	void naoListaReservaEncostadaNoPeriodo() {
		gravar(reserva("2026-12-08T08:00", "2026-12-08T10:00"));
		gravar(reserva("2026-12-08T12:00", "2026-12-08T13:00"));

		assertTrue(idsAfetadosEntre10e12().isEmpty());
	}

	@Test
	void naoListaCanceladaNemEmUso() {
		Reserva confirmada = gravar(reserva("2026-12-08T10:00", "2026-12-08T12:00"));

		Reserva emUso = reserva("2026-12-08T10:00", "2026-12-08T12:00");
		emUso.setStatus(StatusReserva.EM_USO);
		gravar(emUso);

		Reserva cancelada = reserva("2026-12-08T10:00", "2026-12-08T12:00");
		cancelada.setStatus(StatusReserva.CANCELADA);
		gravar(cancelada);

		assertEquals(List.of(confirmada.getId()), idsAfetadosEntre10e12());
	}

	@Test
	void naoListaReservaDeOutraSala() {
		Sala salaB = gravarSala("Sala B");
		Reserva naSalaB = reserva("2026-12-08T10:00", "2026-12-08T11:00");
		naSalaB.setSala(salaB);
		gravar(naSalaB);

		assertTrue(idsAfetadosEntre10e12().isEmpty());
	}

	@Test
	void listaComNomeDoDonoAcessivelAposFecharASessao() {
		gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));

		assertEquals("Lucas Lisboa", afetadasEntre10e12().get(0).getUsuario().getNome());
	}

	@Test
	void previaNaoAlteraAReserva() {
		Reserva r = gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));

		afetadasEntre10e12();

		assertReservaInalterada(r);
		assertEquals(1L, contarReservas());
	}
}
