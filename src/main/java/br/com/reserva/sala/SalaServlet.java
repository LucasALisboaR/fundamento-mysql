package br.com.reserva.sala;

import java.io.IOException;
import java.time.DateTimeException;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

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
import br.com.reserva.recurso.Recurso;

@WebServlet("/admin/salas")
public class SalaServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;

	private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");
	private static final List<String> FUSOS = List.of("America/Sao_Paulo", "America/Manaus", "America/Cuiaba",
			"America/Porto_Velho", "America/Rio_Branco", "America/Noronha", "America/New_York", "Europe/Lisbon",
			"UTC");

	private final ConsultaService consulta = new ConsultaService();
	private final SalaService salaService = new SalaService();

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		Mensagens.entregarNaPagina(req);
		mostrarTela(req, resp);
	}

	@Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		String acao = String.valueOf(req.getParameter("acao"));
		try {
			if ("recursos".equals(acao)) {
				Long salaId = Parametros.id(req.getParameter("salaId"), "A sala não existe.");
				salaService.definirRecursos(salaId, Parametros.ids(req.getParameterValues("recursoId"),
						"Recurso não encontrado."), UsuarioLogado.de(req));
				Mensagens.sucesso(req, "Recursos da sala atualizados.");
			} else {
				Sala sala = salaService.criar(req.getParameter("nome"),
						Parametros.inteiroOpcional(req.getParameter("capacidade"), "Capacidade inválida."),
						lerFuso(req.getParameter("fuso")), Parametros.horaOpcional(req.getParameter("abertura")),
						Parametros.horaOpcional(req.getParameter("fechamento")),
						Parametros.diasDaSemana(req.getParameterValues("dias")),
						Parametros.ids(req.getParameterValues("recursoId"), "Recurso não encontrado."),
						UsuarioLogado.de(req));
				Mensagens.sucesso(req, "Sala \"" + sala.getNome() + "\" criada.");
			}
			resp.sendRedirect(req.getContextPath() + "/admin/salas");
		} catch (RegraNegocioException e) {
			req.setAttribute("mensagemErro", e.getMessage());
			req.setAttribute("erroNaCriacao", !"recursos".equals(acao));
			mostrarTela(req, resp);
		}
	}

	private void mostrarTela(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		req.setAttribute("salas", consulta.listarSalas().stream().map(this::paraLista).toList());
		req.setAttribute("recursos", consulta.listarRecursos());
		req.setAttribute("fusos", FUSOS);
		req.setAttribute("horarios", horarios());
		req.getRequestDispatcher("/WEB-INF/jsp/salas.jsp").forward(req, resp);
	}

	private SalaNaLista paraLista(Sala sala) {
		String dias = sala.getDiasFuncionamento().stream().sorted()
				.map(d -> d.getDisplayName(TextStyle.SHORT, PT_BR)).collect(Collectors.joining(", "));
		List<String> recursos = sala.getRecursos().stream().map(Recurso::getNome).sorted().toList();
		Set<Long> recursoIds = sala.getRecursos().stream().map(Recurso::getId).collect(Collectors.toSet());
		return new SalaNaLista(sala.getId(), sala.getNome(), sala.getCapacidade(), sala.getFuso().getId(),
				sala.getAbertura() + " – " + sala.getFechamento(), dias, recursos, recursoIds);
	}

	private ZoneId lerFuso(String texto) {
		if (Parametros.vazio(texto)) {
			return null;
		}
		try {
			return ZoneId.of(texto.trim());
		} catch (DateTimeException e) {
			throw new RegraNegocioException("Fuso horário inválido.");
		}
	}

	private List<String> horarios() {
		List<String> lista = new ArrayList<>();
		for (LocalTime h = LocalTime.MIDNIGHT;; h = h.plusMinutes(15)) {
			lista.add(h.toString());
			if (h.equals(LocalTime.of(23, 45))) {
				return lista;
			}
		}
	}
}
