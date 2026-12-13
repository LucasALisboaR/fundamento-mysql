package br.com.reserva.comum.web;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

import br.com.reserva.usuario.Usuario;

public final class UsuarioLogado {

	public static final String ATRIBUTO = "usuarioLogado";

	private UsuarioLogado() {
	}

	public static Usuario de(HttpServletRequest req) {
		HttpSession session = req.getSession(false);
		return session == null ? null : (Usuario) session.getAttribute(ATRIBUTO);
	}
}
