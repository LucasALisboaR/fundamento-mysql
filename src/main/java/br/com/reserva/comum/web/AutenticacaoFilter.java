package br.com.reserva.comum.web;

import java.io.IOException;
import java.time.Clock;
import java.util.Optional;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.HttpFilter;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import br.com.reserva.comum.log.Eventos;
import br.com.reserva.usuario.Usuario;
import br.com.reserva.usuario.UsuarioService;

@WebFilter("/*")
public class AutenticacaoFilter extends HttpFilter {

	private static final long serialVersionUID = 1L;

	private final UsuarioService usuarioService = new UsuarioService(Clock.systemUTC());

	@Override
	protected void doFilter(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
			throws IOException, ServletException {
		req.setCharacterEncoding("UTF-8");

		String caminho = req.getServletPath();
		boolean publico = caminho.equals("/entrar") || caminho.equals("/health") || caminho.startsWith("/static/");
		if (publico) {
			chain.doFilter(req, resp);
			return;
		}

		Usuario daSessao = UsuarioLogado.de(req);
		if (daSessao == null) {
			resp.sendRedirect(req.getContextPath() + "/entrar");
			return;
		}

		Optional<Usuario> atual = usuarioService.buscar(daSessao.getId());
		if (atual.isEmpty() || !atual.get().isAtivo()) {
			req.getSession().invalidate();
			Eventos.registrar("Usuário " + daSessao.getId() + " desconectado: conta desativada.");
			Mensagens.erro(req, "Sua conta foi desativada.");
			resp.sendRedirect(req.getContextPath() + "/entrar");
			return;
		}

		req.getSession().setAttribute(UsuarioLogado.ATRIBUTO, atual.get());
		chain.doFilter(req, resp);
	}
}
