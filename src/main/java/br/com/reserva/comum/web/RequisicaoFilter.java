package br.com.reserva.comum.web;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpFilter;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import br.com.reserva.comum.log.ContextoDeLog;
import br.com.reserva.usuario.Usuario;

public class RequisicaoFilter extends HttpFilter {

	private static final long serialVersionUID = 1L;
	private static final Logger LOG = Logger.getLogger(RequisicaoFilter.class.getName());
	public static final String CABECALHO = "X-Request-Id";

	@Override
	protected void doFilter(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
			throws IOException, ServletException {
		String id = ContextoDeLog.novoId();
		Usuario usuario = UsuarioLogado.de(req);
		ContextoDeLog.iniciar(id, usuario == null ? null : usuario.getId());
		resp.setHeader(CABECALHO, id);

		String caminho = req.getServletPath() + (req.getPathInfo() == null ? "" : req.getPathInfo());
		long inicio = System.nanoTime();
		boolean falhou = false;
		try {
			chain.doFilter(req, resp);
		} catch (IOException | ServletException | RuntimeException | Error e) {
			falhou = true;
			LOG.log(Level.SEVERE, "Erro não tratado em " + req.getMethod() + " " + caminho, e);
			throw e;
		} finally {
			long ms = (System.nanoTime() - inicio) / 1_000_000;
			int status = falhou ? HttpServletResponse.SC_INTERNAL_SERVER_ERROR : resp.getStatus();
			LOG.log(nivel(caminho, status),
					() -> req.getMethod() + " " + caminho + " -> " + status + " (" + ms + " ms)");
			ContextoDeLog.limpar();
		}
	}

	private static Level nivel(String caminho, int status) {
		if (status >= 500) {
			return Level.WARNING;
		}
		return caminho.startsWith("/static/") ? Level.FINE : Level.INFO;
	}
}
