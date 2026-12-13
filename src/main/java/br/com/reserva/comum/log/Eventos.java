package br.com.reserva.comum.log;

import java.util.logging.Logger;

/*
 * Trilha dos eventos de negócio (reserva criada, cancelada, check-in,
 * bloqueio...). Um logger só, com nome fixo, para filtrar a auditoria:
 *
 *   grep "br.com.reserva.eventos" catalina.out
 *
 * Erros técnicos ficam no logger da própria classe; aqui só o que mudou.
 */
public final class Eventos {

	public static final String NOME = "br.com.reserva.eventos";
	private static final Logger LOG = Logger.getLogger(NOME);

	private Eventos() {
	}

	public static void registrar(String mensagem) {
		LOG.info(mensagem);
	}
}
