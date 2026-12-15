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
import br.com.reserva.comum.web.Parametros;
import br.com.reserva.comum.web.UsuarioLogado;
import br.com.reserva.usuario.Usuario;
import br.com.reserva.usuario.UsuarioService;
import br.com.reserva.usuario.enums.Perfil;

@WebServlet("/admin/usuarios")
public class UsuarioServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;

	private final UsuarioService usuarioService = new UsuarioService(Clock.systemUTC());

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		Mensagens.entregarNaPagina(req);
		mostrarTela(req, resp);
	}

	@Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		if ("perfil".equals(req.getParameter("acao"))) {
			alterarPerfil(req, resp);
			return;
		}
		try {
			Usuario criado = usuarioService.criar(req.getParameter("nome"), lerPerfil(req.getParameter("perfil")),
					UsuarioLogado.de(req).getId());
			Mensagens.sucesso(req, "Usuário \"" + criado.getNome() + "\" criado.");
			resp.sendRedirect(req.getContextPath() + "/admin/usuarios");
		} catch (RegraNegocioException e) {
			Mensagens.erroNaPagina(req, e);
			req.setAttribute("erroNaCriacao", true);
			mostrarTela(req, resp);
		}
	}

	private void alterarPerfil(HttpServletRequest req, HttpServletResponse resp) throws IOException {
		try {
			Usuario editado = usuarioService.editarPerfil(lerPerfil(req.getParameter("perfil")),
					Parametros.id(req.getParameter("usuarioId"), "Usuário não encontrado."),
					UsuarioLogado.de(req).getId());
			Mensagens.sucesso(req, "\"" + editado.getNome() + "\" agora é "
					+ (editado.ehAdministrador() ? "administrador." : "colaborador."));
		} catch (RegraNegocioException e) {
			Mensagens.erro(req, e);
		}
		resp.sendRedirect(req.getContextPath() + "/admin/usuarios");
	}

	private void mostrarTela(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		req.setAttribute("usuarios", usuarioService.listarTodos());
		req.getRequestDispatcher("/WEB-INF/jsp/usuarios.jsp").forward(req, resp);
	}

	private Perfil lerPerfil(String texto) {
		try {
			return texto == null ? null : Perfil.valueOf(texto);
		} catch (IllegalArgumentException e) {
			throw new RegraNegocioException("O perfil deve ser um perfil valido.");
		}
	}
}
