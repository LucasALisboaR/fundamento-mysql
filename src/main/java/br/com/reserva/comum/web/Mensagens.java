package br.com.reserva.comum.web;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

public final class Mensagens {

	private static final String SUCESSO = "mensagemSucesso";
	private static final String ERRO = "mensagemErro";

	private Mensagens() {
	}

	public static void sucesso(HttpServletRequest req, String texto) {
		req.getSession().setAttribute(SUCESSO, texto);
	}

	public static void erro(HttpServletRequest req, String texto) {
		req.getSession().setAttribute(ERRO, texto);
	}

	public static void entregarNaPagina(HttpServletRequest req) {
		HttpSession session = req.getSession();
		for (String chave : new String[] { SUCESSO, ERRO }) {
			req.setAttribute(chave, session.getAttribute(chave));
			session.removeAttribute(chave);
		}
	}
}
