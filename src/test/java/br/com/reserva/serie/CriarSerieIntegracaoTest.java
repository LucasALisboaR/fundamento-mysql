package br.com.reserva.serie;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.hibernate.Session;
import org.junit.jupiter.api.Test;

import br.com.reserva.comum.excecoes.RegraNegocioException;
import br.com.reserva.comum.ReservaIntegracaoBase;
import br.com.reserva.serie.enums.ModoDeCriacao;
import br.com.reserva.serie.enums.TipoRecorrencia;
import br.com.reserva.serie.records.PedidoDeSerie;
import br.com.reserva.serie.records.PreviaDaSerie;

class CriarSerieIntegracaoTest extends ReservaIntegracaoBase {

	private final SerieService serieService = new SerieService(clock);

	private PreviaDaSerie criarTercaEQuinta(ModoDeCriacao modo) {
		PedidoDeSerie pedido = new PedidoDeSerie(sala.getId(), "Daily", 5, LocalDate.parse("2026-12-08"),
				LocalDate.parse("2026-12-18"), LocalTime.of(10, 0), LocalTime.of(11, 0), TipoRecorrencia.SEMANAL,
				Set.of(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY));
		return serieService.criar(pedido, modo, usuario);
	}

	private long contarSeries() {
		try (Session session = sessionFactory().openSession()) {
			return session.createQuery("select count(s) from SerieReserva s", Long.class).getSingleResult();
		}
	}

	private long contarReservasDaSerie() {
		try (Session session = sessionFactory().openSession()) {
			return session.createQuery("select count(r) from Reserva r where r.serie is not null", Long.class)
					.getSingleResult();
		}
	}

	private void assertRecusa(String mensagem, ModoDeCriacao modo) {
		RegraNegocioException e = assertThrows(RegraNegocioException.class, () -> criarTercaEQuinta(modo));
		assertEquals(mensagem, e.getMessage());
	}

	@Test
	void tudoOuNadaSemConflitoCriaTodasNaMesmaSerie() {
		criarTercaEQuinta(ModoDeCriacao.TUDO_OU_NADA);

		assertEquals(1, contarSeries());
		assertEquals(4, contarReservasDaSerie());
	}

	@Test
	void tudoOuNadaComConflitoNaoGravaNada() {
		gravar(reserva("2026-12-10T10:00", "2026-12-10T11:00"));

		assertRecusa("Há ocorrências em conflito; nenhuma reserva foi criada.", ModoDeCriacao.TUDO_OU_NADA);

		assertEquals(1, contarReservas());
		assertEquals(0, contarSeries());
	}

	@Test
	void soLivresComConflitoCriaSoAsLivres() {
		gravar(reserva("2026-12-10T10:00", "2026-12-10T11:00"));

		PreviaDaSerie resultado = criarTercaEQuinta(ModoDeCriacao.SO_LIVRES);

		assertEquals(1, resultado.conflitantes().size());
		assertEquals(3, contarReservasDaSerie());
		assertEquals(4, contarReservas());
	}

	@Test
	void soLivresSemNenhumaLivreNaoGravaNada() {
		gravarBloqueio(sala, "2026-12-08T07:00", "2026-12-18T22:00");

		assertRecusa("Nenhuma ocorrência livre para criar.", ModoDeCriacao.SO_LIVRES);

		assertEquals(0, contarReservas());
		assertEquals(0, contarSeries());
	}

	@Test
	void modoNuloSeComportaComoTudoOuNada() {
		gravar(reserva("2026-12-10T10:00", "2026-12-10T11:00"));

		assertRecusa("Há ocorrências em conflito; nenhuma reserva foi criada.", null);

		assertEquals(0, contarSeries());
	}

	@Test
	void dezThreadsCriandoAMesmaSerieSoUmaGrava() throws Exception {
		int quantidade = 10;
		ExecutorService executor = Executors.newFixedThreadPool(quantidade);
		CountDownLatch largada = new CountDownLatch(1);
		AtomicInteger sucessos = new AtomicInteger();
		AtomicInteger recusas = new AtomicInteger();

		for (int i = 0; i < quantidade; i++) {
			executor.submit(() -> {
				try {
					largada.await();
					criarTercaEQuinta(ModoDeCriacao.TUDO_OU_NADA);
					sucessos.incrementAndGet();
				} catch (RegraNegocioException e) {
					recusas.incrementAndGet();
				} catch (Exception e) {
					e.printStackTrace();
				}
			});
		}

		largada.countDown();
		executor.shutdown();
		assertTrue(executor.awaitTermination(30, TimeUnit.SECONDS), "As threads não terminaram a tempo");

		assertEquals(1, sucessos.get());
		assertEquals(quantidade - 1, recusas.get());
		assertEquals(1, contarSeries());
		assertEquals(4, contarReservas());
	}
}
