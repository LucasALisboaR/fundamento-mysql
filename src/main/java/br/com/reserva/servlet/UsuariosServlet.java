package br.com.reserva.servlet;

import java.io.IOException;
import java.util.List;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import br.com.reserva.model.Perfil;
import br.com.reserva.model.Usuario;
import br.com.reserva.service.ConsultaService;
import br.com.reserva.service.RegraNegocioException;
import br.com.reserva.service.UsuarioService;

@WebServlet("/admin/usuarios")
public class UsuariosServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;

	private final UsuarioService usuarioService = new UsuarioService();
	private final ConsultaService consulta = new ConsultaService();

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		Mensagens.entregarNaPagina(req);
		List<Usuario> usuarios = consulta.listarUsuarios();
		req.setAttribute("usuarios", usuarios);
		req.getRequestDispatcher("/WEB-INF/jsp/usuarios.jsp").forward(req, resp);
	}
	
	@Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		Usuario usuarioLogado = UsuarioLogado.de(req);
		Long usuarioId = Long.valueOf(req.getParameter("usuarioId"));
		String acao = req.getParameter("acao");
		Perfil perfil = Perfil.valueOf(req.getParameter("perfil"));
		try {
			switch (acao) {
			case "alterarPerfil":
				usuarioService.editarPerfil(perfil, usuarioId, usuarioLogado);
				Mensagens.sucesso(req, "Perfil alterado.");
				resp.sendRedirect(req.getContextPath() + "/admin/usuarios");
				break;
			case "criarUsuario":
				usuarioService.criar(req.getParameter("nome"), perfil, usuarioLogado.getId());
				Mensagens.sucesso(req, "Usuário criado.");
				resp.sendRedirect(req.getContextPath() + "/admin/usuarios");
				break;
			default:
				throw new RegraNegocioException("Ação desconhecida.");
			}
		} catch (RegraNegocioException e) {
			Mensagens.erro(req, e.getMessage());
			req.getRequestDispatcher("/WEB-INF/jsp/usuarios.jsp").forward(req, resp);
		}
	}


}
