package br.com.reserva.usuario.servlets;

import java.io.IOException;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import br.com.reserva.comum.log.Eventos;
import br.com.reserva.comum.web.UsuarioLogado;
import br.com.reserva.usuario.Usuario;

@WebServlet("/sair")
public class SairServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;

	@Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
		HttpSession session = req.getSession(false);
		if (session != null) {
			Usuario usuario = UsuarioLogado.de(req);
			session.invalidate();
			if (usuario != null) {
				Eventos.registrar("Usuário " + usuario.getId() + " saiu.");
			}
		}
		resp.sendRedirect(req.getContextPath() + "/entrar");
	}
}
