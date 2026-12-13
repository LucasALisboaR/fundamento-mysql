package br.com.reserva.comum.web;

import java.io.IOException;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.HttpFilter;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebFilter("/*")
public class AutenticacaoFilter extends HttpFilter {

	private static final long serialVersionUID = 1L;

	@Override
	protected void doFilter(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
			throws IOException, ServletException {
		req.setCharacterEncoding("UTF-8");

		String caminho = req.getServletPath();
		// /health é público: quem monitora a aplicação não faz login.
		boolean publico = caminho.equals("/entrar") || caminho.equals("/health") || caminho.startsWith("/static/");

		if (publico || UsuarioLogado.de(req) != null) {
			chain.doFilter(req, resp);
			return;
		}
		resp.sendRedirect(req.getContextPath() + "/entrar");
	}
}
