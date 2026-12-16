package br.com.reserva.servlet;

import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import br.com.reserva.model.Usuario;
import br.com.reserva.service.ConsultaService;
import br.com.reserva.service.RegraNegocioException;
import br.com.reserva.service.UsuarioService;

@WebServlet("/meu-perfil")
public class MeuPerfil extends HttpServlet {

	private static final long serialVersionUID = 1L;

	private final UsuarioService usuarioService = new UsuarioService();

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
			Mensagens.sucesso(req, "Nome alterado.");
			resp.sendRedirect(req.getContextPath() + "/meu-perfil");
		} catch (RegraNegocioException e) {
			Mensagens.erro(req, "Não foi possivel editar o usuário.");
			req.setAttribute("nomeDigitado", req.getParameter("nome"));
			req.getRequestDispatcher("/WEB-INF/jsp/meu-perfil.jsp").forward(req, resp);
		}
	}


}
