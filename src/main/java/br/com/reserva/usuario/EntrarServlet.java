package br.com.reserva.usuario;

import java.io.IOException;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import br.com.reserva.agenda.ConsultaService;
import br.com.reserva.comum.web.Mensagens;
import br.com.reserva.comum.web.UsuarioLogado;

@WebServlet("/entrar")
public class EntrarServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;

	private final ConsultaService consulta = new ConsultaService();

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		req.setAttribute("usuarios", consulta.listarUsuarios());
		Mensagens.entregarNaPagina(req);
		req.getRequestDispatcher("/WEB-INF/jsp/entrar.jsp").forward(req, resp);
	}

	@Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
		Usuario usuario = buscarUsuario(req.getParameter("usuarioId"));
		if (usuario == null) {
			Mensagens.erro(req, "Escolha um usuário da lista.");
			resp.sendRedirect(req.getContextPath() + "/entrar");
			return;
		}

		req.getSession().setAttribute(UsuarioLogado.ATRIBUTO, usuario);
		req.changeSessionId();
		resp.sendRedirect(req.getContextPath() + "/agenda");
	}

	private Usuario buscarUsuario(String id) {
		try {
			return consulta.buscarUsuario(Long.valueOf(id));
		} catch (NumberFormatException e) {
			return null;
		}
	}
}
