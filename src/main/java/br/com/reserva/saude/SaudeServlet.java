package br.com.reserva.saude;

import java.io.IOException;
import java.time.Clock;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import br.com.reserva.reserva.EstadoDoJob;

/*
 * GET /health (público): 200 com status UP quando tudo está bem, 503 com
 * status DOWN quando o banco não responde ou o job da RN09 está atrasado.
 * Feito para monitoramento (ou um "curl" rápido), não para pessoas.
 */
@WebServlet("/health")
public class SaudeServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;

	private final VerificadorDeSaude verificador = new VerificadorDeSaude(Clock.systemUTC());

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
		EstadoDoJob estado = (EstadoDoJob) getServletContext().getAttribute(EstadoDoJob.ATRIBUTO);
		Saude saude = verificador.verificar(estado);

		resp.setStatus(saude.ok() ? HttpServletResponse.SC_OK : HttpServletResponse.SC_SERVICE_UNAVAILABLE);
		resp.setContentType("application/json");
		resp.setCharacterEncoding("UTF-8");
		resp.setHeader("Cache-Control", "no-store");
		resp.getWriter().write(saude.json());
	}
}
