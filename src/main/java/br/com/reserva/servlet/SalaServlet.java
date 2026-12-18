package br.com.reserva.servlet;

import java.io.IOException;
import java.time.Clock;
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

import br.com.reserva.model.Recurso;
import br.com.reserva.model.Sala;
import br.com.reserva.model.Usuario;
import br.com.reserva.service.RecursoService;
import br.com.reserva.service.RegraNegocioException;
import br.com.reserva.service.SalaService;
import br.com.reserva.servlet.view.SalaNaLista;

@WebServlet("/admin/salas")
public class SalaServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;

	private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");
	private static final List<String> FUSOS = List.of("America/Sao_Paulo", "America/Manaus", "America/Cuiaba",
			"America/Porto_Velho", "America/Rio_Branco", "America/Noronha", "America/New_York", "Europe/Lisbon", "UTC");

	private final SalaService salaService = new SalaService(Clock.systemUTC());
	private final RecursoService recursoService = new RecursoService();

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		Mensagens.entregarNaPagina(req);
		mostrarTela(req, resp);
	}

	@Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		String acao = req.getParameter("acao");
		Usuario usuario = UsuarioLogado.de(req);
		Long salaId = req.getParameter("salaId") != null ? Long.valueOf(req.getParameter("salaId")) : null;

		try {
			switch (acao) {
			case "criar":
				Sala sala = salaService.criar(req.getParameter("nome"),
						Parametros.inteiroOpcional(req.getParameter("capacidade"), "Capacidade inválida."),
						lerFuso(req.getParameter("fuso")), Parametros.horaOpcional(req.getParameter("abertura")),
						Parametros.horaOpcional(req.getParameter("fechamento")),
						Parametros.diasDaSemana(req.getParameterValues("dias")),
						Parametros.ids(req.getParameterValues("recursoId"), "Recurso não encontrado."),
						UsuarioLogado.de(req));
				Mensagens.sucesso(req, "Sala \"" + sala.getNome() + "\" criada.");
				break;
			case "recursos":
				salaService.editar(
						null,
						null,
						null,
						null,
						null,
						null,
						Parametros.ids(req.getParameterValues("recursoId"), "Recurso não encontrado."),
						salaId,
						UsuarioLogado.de(req));
				Mensagens.sucesso(req, "Recursos da sala atualizados.");
				break;
			case "alterar":
				salaService.editar(
						req.getParameter("nome"),
						Parametros.inteiroOpcional(req.getParameter("capacidade"),"Capacidade inválida."),
						lerFuso(req.getParameter("fuso")),
						Parametros.horaOpcional(req.getParameter("abertura")),
						Parametros.horaOpcional(req.getParameter("fechamento")),
						Parametros.diasDaSemana(req.getParameterValues("dias")),
						Parametros.ids(req.getParameterValues("recursoId"), "Recurso não encontrado."),
						salaId,
						UsuarioLogado.de(req));
				Mensagens.sucesso(req, "Sala atualizada com sucesso.");
				break;
			case "ativar":
				salaService.ativarOuDesativar(true, salaId, usuario);
				Mensagens.sucesso(req, "Sala ativada com sucesso.");
				break;
			case "desativar":
				salaService.ativarOuDesativar(false, salaId, usuario);
				Mensagens.sucesso(req, "Sala desativada com sucesso.");
				break;

			default:
				throw new RegraNegocioException("Ação não encontrada");
			}
			resp.sendRedirect(req.getContextPath() + "/admin/salas");
		} catch (RegraNegocioException e) {
			req.setAttribute("mensagemErro", e.getMessage());
			req.setAttribute("erroNaCriacao", !"recursos".equals(acao));
			mostrarTela(req, resp);
		}
	}

	private void mostrarTela(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		req.setAttribute("salas", salaService.listarTodas(true).stream().map(this::paraLista).toList());
		req.setAttribute("recursos", recursoService.listar());
		req.setAttribute("fusos", FUSOS);
		req.setAttribute("horarios", horarios());
		req.getRequestDispatcher("/WEB-INF/jsp/salas.jsp").forward(req, resp);
	}

	private SalaNaLista paraLista(Sala sala) {
		String dias = sala.getDiasFuncionamento().stream().sorted().map(d -> d.getDisplayName(TextStyle.SHORT, PT_BR))
				.collect(Collectors.joining(", "));
		List<String> recursos = sala.getRecursos().stream().map(Recurso::getNome).sorted().toList();
		Set<Long> recursoIds = sala.getRecursos().stream().map(Recurso::getId).collect(Collectors.toSet());
		System.out.println(dias);
		return new SalaNaLista(sala.getId(), sala.getNome(), sala.getCapacidade(), sala.getFuso().getId(),
				sala.getAbertura() + " – " + sala.getFechamento(), dias, sala.getAtiva(), sala.getAbertura(),
				sala.getFechamento(), recursos, recursoIds);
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
