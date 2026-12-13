package br.com.reserva.busca;

import java.io.IOException;
import java.time.Clock;
import java.time.LocalTime;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import br.com.reserva.comum.RegraNegocioException;
import br.com.reserva.comum.web.Formatos;
import br.com.reserva.comum.web.Mensagens;
import br.com.reserva.comum.web.Parametros;
import br.com.reserva.recurso.RecursoService;

/* Busca de salas (RN07). Só leitura: forward, sem PRG. */
@WebServlet("/busca")
public class BuscaServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;

	private static final LocalTime PRIMEIRO_HORARIO = LocalTime.of(6, 0);
	private static final LocalTime ULTIMO_HORARIO = LocalTime.of(23, 0);

	private final RecursoService recursoService = new RecursoService();
	private final BuscaService buscaService = new BuscaService(Clock.systemUTC());

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		Mensagens.entregarNaPagina(req);
		req.setAttribute("recursos", recursoService.listarTodos());
		req.setAttribute("horarios", Formatos.horariosDe15Em15(PRIMEIRO_HORARIO, ULTIMO_HORARIO));

		if (req.getParameter("buscar") != null) {
			try {
				req.setAttribute("resultado", buscaService.buscaSalas(
						Parametros.ids(req.getParameterValues("recursoId"), "Recurso inválido."),
						Parametros.inteiroOpcional(req.getParameter("capacidade"), "Número de pessoas inválido."),
						Parametros.dataOpcional(req.getParameter("data")),
						Parametros.horaOpcional(req.getParameter("inicio")),
						Parametros.horaOpcional(req.getParameter("fim"))));
			} catch (RegraNegocioException e) {
				req.setAttribute("mensagemErro", e.getMessage());
			}
		}

		req.getRequestDispatcher("/WEB-INF/jsp/busca.jsp").forward(req, resp);
	}
}
