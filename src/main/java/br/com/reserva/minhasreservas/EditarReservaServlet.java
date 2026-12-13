package br.com.reserva.minhasreservas;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import br.com.reserva.agenda.ConsultaService;
import br.com.reserva.comum.RegraNegocioException;
import br.com.reserva.comum.web.Mensagens;
import br.com.reserva.comum.web.Parametros;
import br.com.reserva.comum.web.UsuarioLogado;
import br.com.reserva.reserva.ReservaService;
import br.com.reserva.sala.Sala;
import br.com.reserva.serie.EscopoDaSerie;
import br.com.reserva.serie.OcorrenciaNaTela;
import br.com.reserva.serie.PreviaDaSerie;
import br.com.reserva.serie.SerieService;
import br.com.reserva.usuario.Usuario;

@WebServlet("/minhas-reservas/editar")
public class EditarReservaServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;

	private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");
	private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("EEE, dd/MM/yyyy", PT_BR);
	private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

	private final ConsultaService consulta = new ConsultaService();
	private final ReservaService reservaService = new ReservaService(Clock.systemUTC());
	private final SerieService serieService = new SerieService(Clock.systemUTC());
	private final MontadorDeMinhasReservas montador = new MontadorDeMinhasReservas(Clock.systemUTC());

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		Optional<ReservaEmEdicao> reserva = buscarEditavel(req);
		if (reserva.isEmpty()) {
			Mensagens.erro(req, "Esta reserva não pode mais ser alterada.");
			resp.sendRedirect(req.getContextPath() + "/minhas-reservas");
			return;
		}
		mostrarFormulario(req, resp, reserva.get());
	}

	@Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		Optional<ReservaEmEdicao> encontrada = buscarEditavel(req);
		if (encontrada.isEmpty()) {
			Mensagens.erro(req, "Esta reserva não pode mais ser alterada.");
			resp.sendRedirect(req.getContextPath() + "/minhas-reservas");
			return;
		}
		ReservaEmEdicao reserva = encontrada.get();
		Usuario usuario = UsuarioLogado.de(req);

		try {
			Long salaId = Parametros.id(req.getParameter("salaId"), "Escolha a sala.");
			String titulo = req.getParameter("titulo");
			LocalTime inicio = Parametros.obrigatorio(Parametros.horaOpcional(req.getParameter("inicio")),
					"Informe o horário de início.");
			LocalTime fim = Parametros.obrigatorio(Parametros.horaOpcional(req.getParameter("fim")),
					"Informe o horário de fim.");

			if (reserva.deSerie()) {
				EscopoDaSerie escopo = MinhasReservasServlet.lerEscopo(req);
				PreviaDaSerie resultado = serieService.editar(reserva.id(), escopo, salaId, titulo, inicio, fim,
						usuario);
				if (!resultado.conflitantes().isEmpty()) {
					mostrarConflitos(req, resp, reserva, salaId, resultado);
					return;
				}
				int quantidade = resultado.livres().size();
				Mensagens.sucesso(req, quantidade == 1 ? "Reserva alterada." : quantidade + " reservas alteradas.");
			} else {
				Sala sala = Parametros.obrigatorio(consulta.buscarSala(salaId), "A sala não existe.");
				LocalDate dia = Parametros.obrigatorio(Parametros.dataOpcional(req.getParameter("data")),
						"Informe o dia.");
				Instant novoInicio = dia.atTime(inicio).atZone(sala.getFuso()).toInstant();
				Instant novoFim = dia.atTime(fim).atZone(sala.getFuso()).toInstant();
				reservaService.editar(reserva.id(), salaId, titulo, novoInicio, novoFim, usuario);
				Mensagens.sucesso(req, "Reserva alterada.");
			}
			resp.sendRedirect(req.getContextPath() + "/minhas-reservas");
		} catch (RegraNegocioException e) {
			req.setAttribute("mensagemErro", e.getMessage());
			mostrarFormulario(req, resp, reserva);
		}
	}

	private Optional<ReservaEmEdicao> buscarEditavel(HttpServletRequest req) {
		Long id;
		try {
			id = Long.valueOf(req.getParameter("id"));
		} catch (NumberFormatException e) {
			return Optional.empty();
		}
		return montador.emEdicao(consulta.listarProximasDoUsuario(UsuarioLogado.de(req), montador.agora()), id);
	}

	private void mostrarConflitos(HttpServletRequest req, HttpServletResponse resp, ReservaEmEdicao reserva,
			Long salaId, PreviaDaSerie resultado) throws ServletException, IOException {
		Sala sala = consulta.buscarSala(salaId);
		List<OcorrenciaNaTela> conflitos = resultado.conflitantes().stream().map(c -> {
			ZonedDateTime inicio = c.ocorrencia().inicio().atZone(sala.getFuso());
			ZonedDateTime fim = c.ocorrencia().fim().atZone(sala.getFuso());
			return new OcorrenciaNaTela(DIA.format(inicio), HORA.format(inicio) + " – " + HORA.format(fim),
					c.motivo());
		}).toList();
		req.setAttribute("conflitos", conflitos);
		req.setAttribute("mensagemErro", "Nada foi alterado: " + conflitos.size()
				+ (conflitos.size() == 1 ? " ocorrência entraria" : " ocorrências entrariam") + " em conflito.");
		mostrarFormulario(req, resp, reserva);
	}

	private void mostrarFormulario(HttpServletRequest req, HttpServletResponse resp, ReservaEmEdicao reserva)
			throws ServletException, IOException {
		req.setAttribute("reserva", reserva);
		req.setAttribute("salas", consulta.listarSalas());
		req.setAttribute("horarios", montador.horarios());
		req.getRequestDispatcher("/WEB-INF/jsp/editar-reserva.jsp").forward(req, resp);
	}
}
