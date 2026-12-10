package br.com.reserva.servlet;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import br.com.reserva.model.Reserva;
import br.com.reserva.model.Sala;
import br.com.reserva.model.StatusReserva;
import br.com.reserva.model.Usuario;
import br.com.reserva.service.ConsultaService;
import br.com.reserva.service.RegraNegocioException;
import br.com.reserva.service.ReservaService;

@WebServlet("/reservas")
public class ReservaAcaoServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;

	private final ReservaService reservaService = new ReservaService(Clock.systemUTC());
	private final ConsultaService consulta = new ConsultaService();

	@Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
		Usuario usuario = UsuarioLogado.de(req);
		String acao = req.getParameter("acao");

		try {
			switch (acao == null ? "" : acao) {
			case "reservar" -> {
				reservaService.reservar(montarReserva(req, usuario));
				Mensagens.sucesso(req, "Reserva criada.");
			}
			case "cancelar" -> {
				reservaService.cancelar(lerId(req.getParameter("reservaId")), usuario);
				Mensagens.sucesso(req, "Reserva cancelada.");
			}
			case "checkin" -> {
				reservaService.fazerCheckin(lerId(req.getParameter("reservaId")), usuario);
				Mensagens.sucesso(req, "Check-in feito. Boa reunião!");
			}
			default -> throw new RegraNegocioException("Ação desconhecida.");
			}
		} catch (RegraNegocioException e) {
			Mensagens.erro(req, e.getMessage());
		}

		resp.sendRedirect(voltarParaAgenda(req));
	}

	private Reserva montarReserva(HttpServletRequest req, Usuario usuario) {
		String titulo = req.getParameter("titulo");
		if (titulo == null || titulo.isBlank()) {
			throw new RegraNegocioException("Informe o título da reserva.");
		}

		Sala sala = consulta.buscarSala(lerId(req.getParameter("salaId")));
		if (sala == null) {
			throw new RegraNegocioException("A sala não existe.");
		}

		LocalDate dia = lerData(req.getParameter("data"));
		Instant inicio = dia.atTime(lerHora(req.getParameter("inicio"))).atZone(sala.getFuso()).toInstant();
		Instant fim = dia.atTime(lerHora(req.getParameter("fim"))).atZone(sala.getFuso()).toInstant();

		return new Reserva(titulo.trim(), inicio, fim, lerParticipantes(req.getParameter("participantes")),
				StatusReserva.CONFIRMADA, null, sala, usuario, null);
	}

	private Long lerId(String texto) {
		try {
			return Long.valueOf(texto);
		} catch (NumberFormatException e) {
			throw new RegraNegocioException("Registro inválido.");
		}
	}

	private int lerParticipantes(String texto) {
		try {
			return Integer.parseInt(texto);
		} catch (NumberFormatException e) {
			throw new RegraNegocioException("Informe o número de participantes.");
		}
	}

	private LocalDate lerData(String texto) {
		try {
			return LocalDate.parse(texto);
		} catch (DateTimeParseException | NullPointerException e) {
			throw new RegraNegocioException("Data inválida.");
		}
	}

	private LocalTime lerHora(String texto) {
		try {
			return LocalTime.parse(texto);
		} catch (DateTimeParseException | NullPointerException e) {
			throw new RegraNegocioException("Horário inválido.");
		}
	}

	private String voltarParaAgenda(HttpServletRequest req) {
		String destino = req.getContextPath() + "/agenda";
		try {
			Long salaId = Long.valueOf(req.getParameter("salaId"));
			LocalDate dia = LocalDate.parse(req.getParameter("data"));
			return destino + "?salaId=" + salaId + "&data=" + dia;
		} catch (RuntimeException e) {
			return destino;
		}
	}
}
