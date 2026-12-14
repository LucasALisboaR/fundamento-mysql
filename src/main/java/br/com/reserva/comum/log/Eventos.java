package br.com.reserva.comum.log;

import java.util.logging.Logger;

public final class Eventos {

	public static final String NOME = "br.com.reserva.eventos";
	private static final Logger LOG = Logger.getLogger(NOME);

	private Eventos() {
	}

	public static void registrar(String mensagem) {
		LOG.info(mensagem);
	}
}
