package br.com.reserva.agenda.servlets;

import java.io.IOException;
import java.time.Clock;
import java.time.LocalDate;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import br.com.reserva.agenda.AgendaService;
import br.com.reserva.agenda.MontadorDaAgenda;
import br.com.reserva.agenda.records.AgendaDoDia;
import br.com.reserva.comum.web.Mensagens;
import br.com.reserva.comum.web.Parametros;
import br.com.reserva.comum.web.UsuarioLogado;
import br.com.reserva.sala.Sala;

@WebServlet(urlPatterns = { "", "/agenda" })
public class AgendaServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;

	private final AgendaService agendaService = new AgendaService(Clock.systemUTC());
	private final MontadorDaAgenda montador = new MontadorDaAgenda(Clock.systemUTC());

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		Mensagens.entregarNaPagina(req);
		AgendaDoDia agenda = agendaService.carregar(Parametros.idOuNulo(req.getParameter("salaId")),
				Parametros.dataOuPadrao(req.getParameter("data"), null));
		req.setAttribute("salas", agenda.salas());

		Sala sala = agenda.sala();
		if (sala != null) {
			mostrarDia(req, agenda, sala);
		}
		req.getRequestDispatcher("/WEB-INF/jsp/agenda.jsp").forward(req, resp);
	}

	private void mostrarDia(HttpServletRequest req, AgendaDoDia agenda, Sala sala) {
		LocalDate dia = agenda.dia();
		LocalDate hoje = montador.hoje(sala);
		req.setAttribute("sala", sala);
		req.setAttribute("dia", dia);
		req.setAttribute("diaAnterior", dia.minusDays(1));
		req.setAttribute("diaSeguinte", dia.plusDays(1));
		req.setAttribute("hoje", hoje);
		req.setAttribute("diaPorExtenso", montador.porExtenso(dia));
		req.setAttribute("salaFunciona", sala.funcionaEm(dia));
		req.setAttribute("diaPassado", dia.isBefore(hoje));
		req.setAttribute("horasAbertas", montador.horasAbertas(sala));
		req.setAttribute("aberturaEmMinutos", sala.getAbertura().toSecondOfDay() / 60);
		req.setAttribute("marcasDeHora", montador.marcasDeHora(sala));
		req.setAttribute("horariosDeInicio", montador.horariosDeInicio(sala, dia));
		req.setAttribute("horariosDeFim", montador.horariosDeFim(sala, dia));
		req.setAttribute("reservas", montador.reservas(sala, UsuarioLogado.de(req), agenda.reservas()));
		req.setAttribute("bloqueios", montador.bloqueios(sala, dia, agenda.bloqueios()));
		req.setAttribute("agoraTopo", montador.posicaoDoAgora(sala, dia));
	}
}
