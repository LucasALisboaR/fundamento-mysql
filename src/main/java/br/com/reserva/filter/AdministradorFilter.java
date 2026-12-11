package br.com.reserva.filter;

import java.io.IOException;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.HttpFilter;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import br.com.reserva.model.Perfil;
import br.com.reserva.model.Usuario;
import br.com.reserva.servlet.UsuarioLogado;

/**
 * Rotas /admin/* só para ADMINISTRADOR. Não depende da ordem dos filtros: sem
 * usuário na sessão, manda para /entrar como o AutenticacaoFilter faria.
 */
@WebFilter("/admin/*")
public class AdministradorFilter extends HttpFilter {

	private static final long serialVersionUID = 1L;

	@Override
	protected void doFilter(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
			throws IOException, ServletException {
		Usuario usuario = UsuarioLogado.de(req);
		if (usuario == null) {
			resp.sendRedirect(req.getContextPath() + "/entrar");
			return;
		}
		if (usuario.getPerfil() != Perfil.ADMINISTRADOR) {
			resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Esta área é só para administradores.");
			return;
		}
		chain.doFilter(req, resp);
	}
}
