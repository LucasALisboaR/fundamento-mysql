package br.com.reserva.comum.log;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.logging.Formatter;
import java.util.logging.LogRecord;

/*
 * Uma linha por registro, fácil de ler e de filtrar com grep:
 *
 * 2026-12-08T13:00:00.123Z INFO    [req=3f9a1c2e usuario=7] br.com.reserva.eventos - Reserva 42 criada ...
 *
 * Fora de uma requisição (ex.: inicialização) o colchete sai vazio: [-].
 */
public class FormatoDeLog extends Formatter {

	@Override
	public String format(LogRecord registro) {
		StringBuilder linha = new StringBuilder(160)
				.append(registro.getInstant())
				.append(' ')
				.append(String.format("%-7s", registro.getLevel().getName()))
				.append(' ')
				.append(contexto())
				.append(' ')
				.append(registro.getLoggerName())
				.append(" - ")
				.append(formatMessage(registro))
				.append(System.lineSeparator());

		if (registro.getThrown() != null) {
			StringWriter pilha = new StringWriter();
			registro.getThrown().printStackTrace(new PrintWriter(pilha));
			linha.append(pilha);
		}
		return linha.toString();
	}

	private static String contexto() {
		String requisicao = ContextoDeLog.requisicao();
		Long usuario = ContextoDeLog.usuario();
		if (requisicao == null && usuario == null) {
			return "[-]";
		}
		return "[req=" + (requisicao == null ? "-" : requisicao) + " usuario=" + (usuario == null ? "-" : usuario)
				+ "]";
	}
}
