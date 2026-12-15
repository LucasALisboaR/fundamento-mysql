package br.com.reserva.busca;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import br.com.reserva.comum.excecoes.RegraNegocioException;
import br.com.reserva.comum.ReservaIntegracaoBase;
import br.com.reserva.recurso.Recurso;

class BuscaIntegracaoTest extends ReservaIntegracaoBase {

	private static final LocalDate TERCA = LocalDate.parse("2026-12-08");

	private final BuscaService buscaService = new BuscaService(clock);

	private Recurso projetor;
	private Recurso tv;
	private Recurso video;

	@BeforeEach
	void criarRecursos() {
		projetor = gravarRecurso("Projetor");
		tv = gravarRecurso("TV");
		video = gravarRecurso("Videoconferência");
	}

	private List<String> nomes(List<SalaEncontrada> encontradas) {
		return encontradas.stream().map(e -> e.sala().getNome()).toList();
	}

	private List<SalaEncontrada> buscarDas10As11(LocalDate dia) {
		return buscaService.buscaSalas(null, null, dia, LocalTime.of(10, 0), LocalTime.of(11, 0));
	}

	@Test
	void quemAtendeMaisRecursosFicaNoTopo() {
		gravarSala("Alfa", 10, projetor);
		gravarSala("Beta", 10, projetor, tv, video);
		gravarSala("Gama", 10, projetor, tv);

		List<SalaEncontrada> encontradas = buscaService.buscaSalas(
				Set.of(projetor.getId(), tv.getId(), video.getId()), null, null, null, null);

		assertEquals(List.of("Beta", "Gama", "Alfa", "Sala Integração"), nomes(encontradas));
		assertTrue(encontradas.get(0).recursosFaltando().isEmpty());
		assertEquals(List.of("Videoconferência"), encontradas.get(1).recursosFaltando());
		assertEquals(List.of("TV", "Videoconferência"), encontradas.get(2).recursosFaltando());
	}

	@Test
	void nenhumaAtendeTudoMasAsMaisProximasVemPrimeiro() {
		gravarSala("Alfa", 10, projetor, tv);

		List<SalaEncontrada> encontradas = buscaService.buscaSalas(
				Set.of(projetor.getId(), tv.getId(), video.getId()), null, null, null, null);

		assertEquals("Alfa", encontradas.get(0).sala().getNome());
		assertEquals(List.of("Videoconferência"), encontradas.get(0).recursosFaltando());
	}

	@Test
	void semRecursosPedidosTodasAtendemEmOrdemDeNome() {
		gravarSala("Gama", 10, tv);
		gravarSala("Alfa", 10);

		List<SalaEncontrada> encontradas = buscaService.buscaSalas(null, null, null, null, null);

		assertEquals(List.of("Alfa", "Gama", "Sala Integração"), nomes(encontradas));
		assertTrue(encontradas.stream().allMatch(e -> e.recursosFaltando().isEmpty()));
	}

	@Test
	void capacidadeMinimaFiltra() {
		gravarSala("Pequena", 4);
		gravarSala("Grande", 12);

		List<SalaEncontrada> encontradas = buscaService.buscaSalas(null, 8, null, null, null);

		assertEquals(List.of("Grande", "Sala Integração"), nomes(encontradas));
	}

	@Test
	void salaOcupadaNoHorarioSaiDaLista() {
		gravarSala("Alfa", 10);
		gravar(reserva("2026-12-08T10:30", "2026-12-08T11:30"));

		assertEquals(List.of("Alfa"), nomes(buscarDas10As11(TERCA)));
	}

	@Test
	void reservaQueTerminaNoInicioDaBuscaNaoAtrapalha() {
		gravar(reserva("2026-12-08T09:00", "2026-12-08T10:00"));

		assertEquals(List.of("Sala Integração"), nomes(buscarDas10As11(TERCA)));
	}

	@Test
	void salaBloqueadaNoHorarioSaiDaLista() {
		gravarSala("Alfa", 10);
		gravarBloqueio(sala, "2026-12-08T08:00", "2026-12-08T18:00");

		assertEquals(List.of("Alfa"), nomes(buscarDas10As11(TERCA)));
	}

	@Test
	void salaFechadaNoHorarioSaiDaLista() {
		gravarSala("Alfa", 10);

		List<SalaEncontrada> encontradas = buscaService.buscaSalas(null, null, TERCA, LocalTime.of(20, 0),
				LocalTime.of(21, 0));

		assertEquals(List.of("Sala Integração"), nomes(encontradas));
	}

	@Test
	void diaSemFuncionamentoNaoTemSalaLivre() {
		gravarSala("Alfa", 10);

		assertTrue(buscarDas10As11(LocalDate.parse("2026-12-12")).isEmpty());
	}

	@Test
	void horarioIncompletoRecusa() {
		RegraNegocioException e = assertThrows(RegraNegocioException.class,
				() -> buscaService.buscaSalas(null, null, TERCA, LocalTime.of(10, 0), null));

		assertEquals("Para buscar por horário, informe o dia, o início e o fim.", e.getMessage());
	}

	@Test
	void horarioInvertidoRecusa() {
		RegraNegocioException e = assertThrows(RegraNegocioException.class,
				() -> buscaService.buscaSalas(null, null, TERCA, LocalTime.of(11, 0), LocalTime.of(10, 0)));

		assertEquals("O horário final deve ser depois do horário inicial.", e.getMessage());
	}
}
