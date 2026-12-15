package br.com.reserva.saude;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

import br.com.reserva.comum.IntegracaoMySqlTest;
import br.com.reserva.reserva.listener.EstadoDoJob;

class VerificadorDeSaudeIntegracaoTest extends IntegracaoMySqlTest {

	private static final Instant AGORA = Instant.parse("2026-12-08T13:00:00Z");

	private final VerificadorDeSaude verificador = new VerificadorDeSaude(Clock.fixed(AGORA, ZoneOffset.UTC));

	private static Instant atras(long minutos) {
		return AGORA.minus(Duration.ofMinutes(minutos));
	}

	@Test
	void bancoRespondendoEJobEmDiaEstaUp() {
		EstadoDoJob estado = new EstadoDoJob(atras(30));
		estado.registrarSucesso(atras(1), 2);

		Saude saude = verificador.verificar(estado);

		assertTrue(saude.ok());
		assertEquals("UP", saude.banco());
		assertNull(saude.erroBanco());
		assertEquals("OK", saude.job());
		assertEquals(atras(1), saude.ultimoSucessoJob());
	}

	@Test
	void logoDepoisDeSubirSemExecucaoAindaEstaIniciando() {
		Saude saude = verificador.verificar(new EstadoDoJob(atras(1)));

		assertTrue(saude.ok());
		assertEquals("INICIANDO", saude.job());
	}

	@Test
	void jobSemSucessoHaMaisDeTresMinutosDerrubaOStatus() {
		EstadoDoJob estado = new EstadoDoJob(atras(30));
		estado.registrarSucesso(atras(4), 0);
		estado.registrarFalha(atras(1), new IllegalStateException("sem conexão"));

		Saude saude = verificador.verificar(estado);

		assertFalse(saude.ok());
		assertEquals("ATRASADO", saude.job());
		assertEquals("IllegalStateException: sem conexão", saude.erroJob());
	}

	@Test
	void jobQueNuncaRodouDepoisDoPrazoEstaAtrasado() {
		assertEquals("ATRASADO", verificador.verificar(new EstadoDoJob(atras(4))).job());
		assertEquals("ATRASADO", verificador.verificar(null).job());
	}

	@Test
	void jsonTemOsCamposEEscapaTexto() {
		Saude saude = new Saude(false, "DOWN", 12, "Erro \"x\"\nlinha 2", "OK", AGORA, AGORA, null);

		assertEquals("{\"status\":\"DOWN\",\"banco\":{\"status\":\"DOWN\",\"tempoMs\":12,"
				+ "\"erro\":\"Erro \\\"x\\\"\\nlinha 2\"},\"jobCicloDeVida\":{\"status\":\"OK\","
				+ "\"ultimaExecucao\":\"2026-12-08T13:00:00Z\",\"ultimoSucesso\":\"2026-12-08T13:00:00Z\","
				+ "\"erro\":null}}", saude.json());
	}
}
