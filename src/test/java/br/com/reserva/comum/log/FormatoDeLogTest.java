package br.com.reserva.comum.log;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.logging.Level;
import java.util.logging.LogRecord;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class FormatoDeLogTest {

	private final FormatoDeLog formato = new FormatoDeLog();

	@AfterEach
	void limpar() {
		ContextoDeLog.limpar();
	}

	private LogRecord registro(Level nivel, String mensagem) {
		LogRecord r = new LogRecord(nivel, mensagem);
		r.setInstant(Instant.parse("2026-12-08T13:00:00.123Z"));
		r.setLoggerName("br.com.reserva.eventos");
		return r;
	}

	@Test
	void umaLinhaComDataNivelContextoLoggerEMensagem() {
		ContextoDeLog.iniciar("3f9a1c2e", 7L);

		String linha = formato.format(registro(Level.INFO, "Reserva 42 criada."));

		assertEquals("2026-12-08T13:00:00.123Z INFO    [req=3f9a1c2e usuario=7] br.com.reserva.eventos"
				+ " - Reserva 42 criada." + System.lineSeparator(), linha);
	}

	@Test
	void foraDeUmaRequisicaoOContextoFicaVazio() {
		String linha = formato.format(registro(Level.WARNING, "Atenção"));

		assertTrue(linha.contains(" WARNING [-] "), linha);
	}

	@Test
	void requisicaoSemUsuarioMostraTraco() {
		ContextoDeLog.iniciar("job-ciclo", null);

		assertTrue(formato.format(registro(Level.INFO, "x")).contains("[req=job-ciclo usuario=-]"));
	}

	@Test
	void parametrosDaMensagemSaoAplicados() {
		LogRecord r = registro(Level.INFO, "Reserva {0} na sala {1}");
		r.setParameters(new Object[] { 42, "Azul" });

		assertTrue(formato.format(r).contains("- Reserva 42 na sala Azul"));
	}

	@Test
	void excecaoSaiComAPilhaDepoisDaLinha() {
		LogRecord r = registro(Level.SEVERE, "Falhou");
		r.setThrown(new IllegalStateException("banco fora do ar"));

		String texto = formato.format(r);

		assertTrue(texto.contains("- Falhou" + System.lineSeparator()
				+ "java.lang.IllegalStateException: banco fora do ar"), texto);
		assertTrue(texto.contains("\tat "), texto);
	}

	@Test
	void novoIdTemOitoCaracteres() {
		assertEquals(8, ContextoDeLog.novoId().length());
	}
}
