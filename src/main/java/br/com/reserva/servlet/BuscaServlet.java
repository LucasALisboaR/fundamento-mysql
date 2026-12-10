package br.com.reserva.servlet;

import java.io.IOException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import br.com.reserva.service.BuscaService;
import br.com.reserva.service.ConsultaService;
import br.com.reserva.service.RegraNegocioException;

@WebServlet("/busca")
public class BuscaServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;

	private static final LocalTime PRIMEIRO_HORARIO = LocalTime.of(6, 0);
	private static final LocalTime ULTIMO_HORARIO = LocalTime.of(23, 0);

	private final ConsultaService consulta = new ConsultaService();
	private final BuscaService buscaService = new BuscaService(Clock.systemUTC());

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		Mensagens.entregarNaPagina(req);
		req.setAttribute("recursos", consulta.listarRecursos());
		req.setAttribute("horarios", horarios());

		if (req.getParameter("buscar") != null) {
			try {
				req.setAttribute("resultado", buscaService.buscaSalas(lerRecursos(req.getParameterValues("recursoId")),
						lerCapacidade(req.getParameter("capacidade")), lerData(req.getParameter("data")),
						lerHora(req.getParameter("inicio")), lerHora(req.getParameter("fim"))));
			} catch (RegraNegocioException e) {
				req.setAttribute("mensagemErro", e.getMessage());
			}
		}

		req.getRequestDispatcher("/WEB-INF/jsp/busca.jsp").forward(req, resp);
	}

	private List<String> horarios() {
		List<String> lista = new ArrayList<>();
		for (LocalTime h = PRIMEIRO_HORARIO; !h.isAfter(ULTIMO_HORARIO); h = h.plusMinutes(15)) {
			lista.add(h.toString());
		}
		return lista;
	}

	private Set<Long> lerRecursos(String[] valores) {
		Set<Long> ids = new HashSet<>();
		if (valores == null) {
			return ids;
		}
		for (String valor : valores) {
			try {
				ids.add(Long.valueOf(valor));
			} catch (NumberFormatException e) {
				throw new RegraNegocioException("Recurso inválido.");
			}
		}
		return ids;
	}

	private Integer lerCapacidade(String texto) {
		if (texto == null || texto.isBlank()) {
			return null;
		}
		try {
			return Integer.valueOf(texto.trim());
		} catch (NumberFormatException e) {
			throw new RegraNegocioException("Número de pessoas inválido.");
		}
	}

	private LocalDate lerData(String texto) {
		if (texto == null || texto.isBlank()) {
			return null;
		}
		try {
			return LocalDate.parse(texto);
		} catch (DateTimeParseException e) {
			throw new RegraNegocioException("Data inválida.");
		}
	}

	private LocalTime lerHora(String texto) {
		if (texto == null || texto.isBlank()) {
			return null;
		}
		try {
			return LocalTime.parse(texto);
		} catch (DateTimeParseException e) {
			throw new RegraNegocioException("Horário inválido.");
		}
	}
}
