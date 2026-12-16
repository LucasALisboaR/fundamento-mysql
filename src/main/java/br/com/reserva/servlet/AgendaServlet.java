package br.com.reserva.servlet;

import java.io.IOException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import br.com.reserva.model.Sala;
import br.com.reserva.service.ConsultaService;

@WebServlet(urlPatterns = { "", "/agenda" })
public class AgendaServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;

	private final ConsultaService consulta = new ConsultaService();
	private final MontadorDaAgenda montador = new MontadorDaAgenda(Clock.systemUTC());

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		Mensagens.entregarNaPagina(req);
		List<Sala> salas = consulta.listarSalas();
		req.setAttribute("salas", salas);

		if (salas.isEmpty()) {
			req.getRequestDispatcher("/WEB-INF/jsp/agenda.jsp").forward(req, resp);
			return;
		}

		//req.getParameter pega o parametro da url
		Sala sala = escolherSala(salas, req.getParameter("salaId"));
		LocalDate hoje = montador.hoje(sala);
		
		LocalDate dia = lerData(req.getParameter("data"), hoje);

		req.setAttribute("sala", sala);
		req.setAttribute("dia", dia);
		req.setAttribute("diaAnterior", dia.minusDays(1));
		req.setAttribute("diaSeguinte", dia.plusDays(1));
		req.setAttribute("hoje", hoje);
		req.setAttribute("diaPorExtenso", montador.porExtenso(dia));
		req.setAttribute("salaFunciona", sala.getDiasFuncionamento().contains(dia.getDayOfWeek()));
		req.setAttribute("diaPassado", dia.isBefore(hoje));
		req.setAttribute("horasAbertas", montador.horasAbertas(sala));
		req.setAttribute("aberturaEmMinutos", sala.getAbertura().toSecondOfDay() / 60);
		req.setAttribute("marcasDeHora", montador.marcasDeHora(sala));
		req.setAttribute("horariosDeInicio", montador.horariosDeInicio(sala, dia));
		req.setAttribute("horariosDeFim", montador.horariosDeFim(sala, dia));
		req.setAttribute("reservas",
				montador.reservas(sala, UsuarioLogado.de(req), consulta.listarReservasDoDia(sala, dia)));
		req.setAttribute("bloqueios", montador.bloqueios(sala, dia, consulta.listarBloqueiosDoDia(sala, dia)));
		req.setAttribute("agoraTopo", montador.posicaoDoAgora(sala, dia));

		req.getRequestDispatcher("/WEB-INF/jsp/agenda.jsp").forward(req, resp);
	}

	private Sala escolherSala(List<Sala> salas, String salaId) {
		return salas.stream().filter(s -> s.getId().toString().equals(salaId)).findFirst().orElse(salas.get(0));
	}

	private LocalDate lerData(String texto, LocalDate padrao) {
		try {
			return texto == null || texto.isBlank() ? padrao : LocalDate.parse(texto);
		} catch (DateTimeParseException e) {
			return padrao;
		}
	}
}
