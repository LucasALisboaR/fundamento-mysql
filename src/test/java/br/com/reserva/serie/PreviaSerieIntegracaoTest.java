package br.com.reserva.serie;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

import org.junit.jupiter.api.Test;

import br.com.reserva.comum.ReservaIntegracaoBase;
import br.com.reserva.comum.excecoes.RegraNegocioException;
import br.com.reserva.reserva.Reserva;
import br.com.reserva.reserva.enums.StatusReserva;
import br.com.reserva.serie.enums.TipoRecorrencia;
import br.com.reserva.serie.records.OcorrenciaConflitante;
import br.com.reserva.serie.records.PedidoDeSerie;
import br.com.reserva.serie.records.PreviaDaSerie;

class PreviaSerieIntegracaoTest extends ReservaIntegracaoBase {

	private static final Set<DayOfWeek> TERCA_E_QUINTA = Set.of(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY);

	private final SerieService serieService = new SerieService(clock);

	private PreviaDaSerie previa(TipoRecorrencia tipo, Set<DayOfWeek> dias, String dataInicio, String dataFim) {
		PedidoDeSerie pedido = new PedidoDeSerie(sala.getId(), "Daily", 5, LocalDate.parse(dataInicio),
				LocalDate.parse(dataFim), LocalTime.of(10, 0), LocalTime.of(11, 0), tipo, dias);
		return serieService.previa(pedido, usuario);
	}

	private PreviaDaSerie semanalTercaEQuinta() {
		return previa(TipoRecorrencia.SEMANAL, TERCA_E_QUINTA, "2026-12-08", "2026-12-18");
	}

	private void assertRecusa(String mensagem, TipoRecorrencia tipo, Set<DayOfWeek> dias, String inicio, String fim) {
		RegraNegocioException e = assertThrows(RegraNegocioException.class, () -> previa(tipo, dias, inicio, fim));
		assertEquals(mensagem, e.getMessage());
	}

	@Test
	void semNadaNoCaminhoTodasSaoLivresENadaEGravado() {
		PreviaDaSerie previa = semanalTercaEQuinta();

		assertEquals(4, previa.livres().size());
		assertTrue(previa.conflitantes().isEmpty());
		assertEquals(0, contarReservas());
	}

	@Test
	void reservaExistenteViraConflitante() {
		gravar(reserva("2026-12-10T10:30", "2026-12-10T11:30"));

		PreviaDaSerie previa = semanalTercaEQuinta();

		assertEquals(3, previa.livres().size());
		OcorrenciaConflitante c = previa.conflitantes().get(0);
		assertEquals(horario("2026-12-10T10:00"), c.ocorrencia().inicio());
		assertEquals("Já existe reserva neste horário.", c.motivo());
	}

	@Test
	void bloqueioViraConflitante() {
		gravarBloqueio(sala, "2026-12-15T08:00", "2026-12-15T12:00");

		PreviaDaSerie previa = semanalTercaEQuinta();

		OcorrenciaConflitante c = previa.conflitantes().get(0);
		assertEquals(horario("2026-12-15T10:00"), c.ocorrencia().inicio());
		assertEquals("Sala bloqueada neste horário.", c.motivo());
	}

	@Test
	void reservaCanceladaNaoConflita() {
		Reserva cancelada = reserva("2026-12-10T10:00", "2026-12-10T11:00");
		cancelada.setStatus(StatusReserva.CANCELADA);
		gravar(cancelada);

		assertEquals(4, semanalTercaEQuinta().livres().size());
	}

	@Test
	void ultimoDiaDaJanelaDe60DiasDepoisDoHorarioAtualViraConflitante() {
		PreviaDaSerie previa = previa(TipoRecorrencia.DIARIA, Set.of(), "2027-02-05", "2027-02-05");

		assertTrue(previa.livres().isEmpty());
		assertEquals("A antecedência máxima para reserva é de 60 dias.", previa.conflitantes().get(0).motivo());
	}

	@Test
	void recusaDataFimAlemDe60Dias() {
		assertRecusa("Antecedência máxima de 60 dias para recorrência.", TipoRecorrencia.DIARIA, Set.of(),
				"2027-02-01", "2027-02-06");
	}

	@Test
	void recusaSemanalSemDias() {
		assertRecusa("Para uma recorrência semanal, é necessario informar o(s) dia(s) da recorrência.",
				TipoRecorrencia.SEMANAL, Set.of(), "2026-12-08", "2026-12-18");
	}

	@Test
	void recusaDataFimAntesDaDataInicio() {
		assertRecusa("A data final da série não pode ser antes da data inicial.", TipoRecorrencia.DIARIA, Set.of(),
				"2026-12-18", "2026-12-08");
	}
}
