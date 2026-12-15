package br.com.reserva.usuario.servlets;

import java.io.IOException;
import java.time.Clock;
import java.util.Optional;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import br.com.reserva.comum.log.ContextoDeLog;
import br.com.reserva.comum.log.Eventos;
import br.com.reserva.comum.web.Mensagens;
import br.com.reserva.comum.web.Parametros;
import br.com.reserva.comum.web.UsuarioLogado;
import br.com.reserva.usuario.Usuario;
import br.com.reserva.usuario.UsuarioService;

@WebServlet("/entrar")
public class EntrarServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;

	private final UsuarioService usuarioService = new UsuarioService(Clock.systemUTC());

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		req.setAttribute("usuarios", usuarioService.listarTodos());
		Mensagens.entregarNaPagina(req);
		req.getRequestDispatcher("/WEB-INF/jsp/entrar.jsp").forward(req, resp);
	}

	@Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
		Long id = Parametros.idOuNulo(req.getParameter("usuarioId"));
		Optional<Usuario> usuario = id == null ? Optional.empty() : usuarioService.buscar(id);
		if (usuario.isEmpty() || !usuario.get().isAtivo()) {
			Mensagens.erro(req, "Escolha um usuário da lista.");
			resp.sendRedirect(req.getContextPath() + "/entrar");
			return;
		}

		req.getSession().setAttribute(UsuarioLogado.ATRIBUTO, usuario.get());
		req.changeSessionId();
		ContextoDeLog.definirUsuario(usuario.get().getId());
		Eventos.registrar("Usuário " + usuario.get().getId() + " entrou (" + usuario.get().getPerfil() + ").");
		resp.sendRedirect(req.getContextPath() + "/agenda");
	}
}
