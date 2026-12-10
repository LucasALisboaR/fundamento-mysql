package br.com.reserva.servlet;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

final class Mensagens {

	private static final String SUCESSO = "mensagemSucesso";
	private static final String ERRO = "mensagemErro";

	private Mensagens() {
	}

	static void sucesso(HttpServletRequest req, String texto) {
		req.getSession().setAttribute(SUCESSO, texto);
	}

	static void erro(HttpServletRequest req, String texto) {
		req.getSession().setAttribute(ERRO, texto);
	}

	static void entregarNaPagina(HttpServletRequest req) {
		HttpSession session = req.getSession();
		for (String chave : new String[] { SUCESSO, ERRO }) {
			req.setAttribute(chave, session.getAttribute(chave));
			session.removeAttribute(chave);
		}
	}
}
