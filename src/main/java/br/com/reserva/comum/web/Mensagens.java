package br.com.reserva.comum.web;

import java.util.logging.Level;
import java.util.logging.Logger;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

import br.com.reserva.comum.AcessoNegadoException;
import br.com.reserva.comum.RegraNegocioException;

/*
 * Mensagens para o usuário. As de erro vêm de uma RegraNegocioException e são
 * registradas aqui, num lugar só: acesso negado em WARNING (interessa à
 * segurança), demais recusas de regra em FINE (fazem parte do uso normal).
 */
public final class Mensagens {

	private static final Logger LOG = Logger.getLogger(Mensagens.class.getName());
	private static final String SUCESSO = "mensagemSucesso";
	private static final String ERRO = "mensagemErro";

	private Mensagens() {
	}

	/** Para depois de um redirect (PRG): guarda na sessão até a próxima página. */
	public static void sucesso(HttpServletRequest req, String texto) {
		req.getSession().setAttribute(SUCESSO, texto);
	}

	/** Para depois de um redirect (PRG): guarda na sessão até a próxima página. */
	public static void erro(HttpServletRequest req, RegraNegocioException e) {
		registrar(req, e);
		req.getSession().setAttribute(ERRO, e.getMessage());
	}

	/** Mensagem simples, sem exceção (ex.: escolha inválida na tela de entrada). */
	public static void erro(HttpServletRequest req, String texto) {
		req.getSession().setAttribute(ERRO, texto);
	}

	/** Para a página montada nesta mesma requisição (forward). */
	public static void erroNaPagina(HttpServletRequest req, RegraNegocioException e) {
		erroNaPagina(req, e, "");
	}

	public static void erroNaPagina(HttpServletRequest req, RegraNegocioException e, String complemento) {
		registrar(req, e);
		req.setAttribute(ERRO, e.getMessage() + complemento);
	}

	public static void entregarNaPagina(HttpServletRequest req) {
		HttpSession session = req.getSession();
		for (String chave : new String[] { SUCESSO, ERRO }) {
			req.setAttribute(chave, session.getAttribute(chave));
			session.removeAttribute(chave);
		}
	}

	private static void registrar(HttpServletRequest req, RegraNegocioException e) {
		Level nivel = e instanceof AcessoNegadoException ? Level.WARNING : Level.FINE;
		LOG.log(nivel, () -> "Recusado em " + req.getMethod() + " " + req.getServletPath() + ": " + e.getMessage());
	}
}
