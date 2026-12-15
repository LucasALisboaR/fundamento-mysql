package br.com.reserva.usuario.servlets;

import java.io.IOException;
import java.time.Clock;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import br.com.reserva.comum.excecoes.RegraNegocioException;
import br.com.reserva.comum.web.Mensagens;
import br.com.reserva.comum.web.UsuarioLogado;
import br.com.reserva.usuario.Usuario;
import br.com.reserva.usuario.UsuarioService;

@WebServlet("/meu-perfil")
public class MeuPerfilServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;

	private final UsuarioService usuarioService = new UsuarioService(Clock.systemUTC());

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		Mensagens.entregarNaPagina(req);
		req.getRequestDispatcher("/WEB-INF/jsp/meu-perfil.jsp").forward(req, resp);
	}

	@Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		try {
			Usuario editado = usuarioService.editarNome(req.getParameter("nome"), UsuarioLogado.de(req).getId());
			req.getSession().setAttribute(UsuarioLogado.ATRIBUTO, editado);
			Mensagens.sucesso(req, "Nome alterado para \"" + editado.getNome() + "\".");
			resp.sendRedirect(req.getContextPath() + "/meu-perfil");
		} catch (RegraNegocioException e) {
			Mensagens.erroNaPagina(req, e);
			req.setAttribute("nomeDigitado", req.getParameter("nome"));
			req.getRequestDispatcher("/WEB-INF/jsp/meu-perfil.jsp").forward(req, resp);
		}
	}
}
