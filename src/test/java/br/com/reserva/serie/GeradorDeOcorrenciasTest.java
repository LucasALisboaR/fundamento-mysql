package br.com.reserva.serie;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import br.com.reserva.sala.Sala;
import br.com.reserva.serie.enums.TipoRecorrencia;
import br.com.reserva.serie.records.Ocorrencia;

class GeradorDeOcorrenciasTest {

	private static final ZoneId SP = ZoneId.of("America/Sao_Paulo");
	private static final ZoneId NOVA_YORK = ZoneId.of("America/New_York");
	private static final LocalTime DEZ = LocalTime.of(10, 0);
	private static final LocalTime ONZE = LocalTime.of(11, 0);

	private final Sala salaSegASex = sala(SP, EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY));
	private final Sala salaTodosOsDias = sala(SP, EnumSet.allOf(DayOfWeek.class));

	private static Sala sala(ZoneId fuso, Set<DayOfWeek> diasAbertos) {
		Sala s = new Sala("Sala Teste", 10, fuso, LocalTime.of(7, 0), LocalTime.of(20, 0));
		diasAbertos.forEach(s::addDiaFuncionamento);
		return s;
	}

	private static List<LocalDate> datas(List<Ocorrencia> ocorrencias, ZoneId fuso) {
		return ocorrencias.stream().map(o -> o.inicio().atZone(fuso).toLocalDate()).toList();
	}

	private static List<Ocorrencia> diaria(Sala sala, String inicio, String fim) {
		return GeradorDeOcorrencias.gerar(sala, LocalDate.parse(inicio), LocalDate.parse(fim), DEZ, ONZE,
				TipoRecorrencia.DIARIA, Set.of());
	}

	private static List<Ocorrencia> mensal(Sala sala, String inicio, String fim) {
		return GeradorDeOcorrencias.gerar(sala, LocalDate.parse(inicio), LocalDate.parse(fim), DEZ, ONZE,
				TipoRecorrencia.MENSAL, Set.of());
	}

	@Test
	void diariaDeSegundaASextaGeraCincoOcorrencias() {
		List<Ocorrencia> ocorrencias = diaria(salaSegASex, "2026-12-07", "2026-12-11");

		assertEquals(5, ocorrencias.size());
	}

	@Test
	void converteDataMaisHoraNoFusoDaSalaParaUtc() {
		Ocorrencia primeira = diaria(salaSegASex, "2026-12-07", "2026-12-07").get(0);

		assertEquals(Instant.parse("2026-12-07T13:00:00Z"), primeira.inicio());
		assertEquals(Instant.parse("2026-12-07T14:00:00Z"), primeira.fim());
	}

	@Test
	void diariaPulaOsDiasEmQueASalaNaoFunciona() {
		List<Ocorrencia> ocorrencias = diaria(salaSegASex, "2026-12-11", "2026-12-14");

		assertEquals(List.of(LocalDate.parse("2026-12-11"), LocalDate.parse("2026-12-14")), datas(ocorrencias, SP));
	}

	@Test
	void dataFimIgualAoInicioGeraSoUmaOcorrencia() {
		assertEquals(1, diaria(salaSegASex, "2026-12-07", "2026-12-07").size());
	}

	@Test
	void dataFimAntesDoInicioNaoGeraNada() {
		assertTrue(diaria(salaSegASex, "2026-12-10", "2026-12-07").isEmpty());
	}

	@Test
	void semanalGeraSoNosDiasEscolhidos() {
		List<Ocorrencia> ocorrencias = GeradorDeOcorrencias.gerar(salaSegASex, LocalDate.parse("2026-12-07"),
				LocalDate.parse("2026-12-18"), DEZ, ONZE, TipoRecorrencia.SEMANAL,
				Set.of(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY));

		assertEquals(List.of(LocalDate.parse("2026-12-08"), LocalDate.parse("2026-12-10"),
				LocalDate.parse("2026-12-15"), LocalDate.parse("2026-12-17")), datas(ocorrencias, SP));
	}

	@Test
	void semanalNumDiaEmQueASalaNaoFuncionaNaoGeraNada() {
		List<Ocorrencia> ocorrencias = GeradorDeOcorrencias.gerar(salaSegASex, LocalDate.parse("2026-12-07"),
				LocalDate.parse("2026-12-31"), DEZ, ONZE, TipoRecorrencia.SEMANAL, Set.of(DayOfWeek.SATURDAY));

		assertTrue(ocorrencias.isEmpty());
	}

	@Test
	void mensalNoDia31CaiNoUltimoDiaDosMesesMaisCurtosESempreVoltaAo31() {
		List<Ocorrencia> ocorrencias = mensal(salaTodosOsDias, "2027-01-31", "2027-05-31");

		assertEquals(List.of(LocalDate.parse("2027-01-31"), LocalDate.parse("2027-02-28"),
				LocalDate.parse("2027-03-31"), LocalDate.parse("2027-04-30"), LocalDate.parse("2027-05-31")),
				datas(ocorrencias, SP));
	}

	@Test
	void mensalPulaOMesEmQueODiaCaiComASalaFechada() {
		List<Ocorrencia> ocorrencias = mensal(salaSegASex, "2026-12-07", "2027-03-07");

		assertEquals(List.of(LocalDate.parse("2026-12-07"), LocalDate.parse("2027-01-07")), datas(ocorrencias, SP));
	}

	@Test
	void mantemAHoraLocalQuandoOFusoMudaParaOHorarioDeVerao() {
		Sala salaEmNovaYork = sala(NOVA_YORK, EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY));

		List<Ocorrencia> tercas = GeradorDeOcorrencias.gerar(salaEmNovaYork, LocalDate.parse("2027-03-09"),
				LocalDate.parse("2027-03-16"), DEZ, ONZE, TipoRecorrencia.SEMANAL, Set.of(DayOfWeek.TUESDAY));

		assertEquals(2, tercas.size());
		assertEquals(DEZ, tercas.get(0).inicio().atZone(NOVA_YORK).toLocalTime());
		assertEquals(DEZ, tercas.get(1).inicio().atZone(NOVA_YORK).toLocalTime());
		assertEquals(Duration.ofDays(7).minusHours(1), Duration.between(tercas.get(0).inicio(), tercas.get(1).inicio()));
	}
}
