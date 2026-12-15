package br.com.reserva.sala.servlets;

import java.io.IOException;
import java.time.Clock;
import java.time.DateTimeException;
import java.time.DayOfWeek;
import java.time.ZoneId;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import br.com.reserva.comum.excecoes.RegraNegocioException;
import br.com.reserva.comum.web.Formatos;
import br.com.reserva.comum.web.Mensagens;
import br.com.reserva.comum.web.Parametros;
import br.com.reserva.comum.web.UsuarioLogado;
import br.com.reserva.recurso.Recurso;
import br.com.reserva.recurso.RecursoService;
import br.com.reserva.sala.Sala;
import br.com.reserva.sala.SalaService;
import br.com.reserva.sala.records.SalaNaLista;

@WebServlet("/admin/salas")
public class SalaServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;

	private static final List<String> FUSOS = List.of("America/Sao_Paulo", "America/Manaus", "America/Cuiaba",
			"America/Porto_Velho", "America/Rio_Branco", "America/Noronha", "America/New_York", "Europe/Lisbon", "UTC");

	private final RecursoService recursoService = new RecursoService();
	private final SalaService salaService = new SalaService(Clock.systemUTC());

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		Mensagens.entregarNaPagina(req);
		mostrarTela(req, resp);
	}

	@Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		String acao = String.valueOf(req.getParameter("acao"));
		try {
			if ("editar".equals(acao)) {
				Sala sala = salaService.editar(req.getParameter("nome"),
						Parametros.inteiroOpcional(req.getParameter("capacidade"), "Capacidade inválida."),
						Parametros.ids(req.getParameterValues("recursoId"), "Recurso não encontrado."),
						lerFuso(req.getParameter("fuso")), Parametros.horaOpcional(req.getParameter("abertura")),
						Parametros.horaOpcional(req.getParameter("fechamento")),
						new ArrayList<>(Parametros.diasDaSemana(req.getParameterValues("dias"))),
						Parametros.id(req.getParameter("salaId"), "A sala não existe."), UsuarioLogado.de(req));
				Mensagens.sucesso(req, "Sala \"" + sala.getNome() + "\" atualizada.");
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
			Mensagens.erroNaPagina(req, e);
			if ("editar".equals(acao)) {
				req.setAttribute("erroNaEdicao", Parametros.idOuNulo(req.getParameter("salaId")));
			} else {
				req.setAttribute("erroNaCriacao", true);
			}
			mostrarTela(req, resp);
		}
	}

	private void mostrarTela(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		req.setAttribute("salas", salaService.listarTodas().stream().map(this::paraLista).toList());
		req.setAttribute("recursos", recursoService.listarTodos());
		req.setAttribute("fusos", FUSOS);
		req.setAttribute("horarios", Formatos.horariosDoDia());
		req.getRequestDispatcher("/WEB-INF/jsp/salas.jsp").forward(req, resp);
	}

	private SalaNaLista paraLista(Sala sala) {
		String dias = sala.getDiasFuncionamento().stream().sorted()
				.map(d -> d.getDisplayName(TextStyle.SHORT, Formatos.PT_BR)).collect(Collectors.joining(", "));
		List<String> recursos = sala.getRecursos().stream().map(Recurso::getNome).sorted().toList();
		Set<Long> recursoIds = sala.getRecursos().stream().map(Recurso::getId).collect(Collectors.toSet());
		Set<String> diasCodigos = sala.getDiasFuncionamento().stream().map(DayOfWeek::name)
				.collect(Collectors.toSet());
		return new SalaNaLista(sala.getId(), sala.getNome(), sala.getCapacidade(), sala.getFuso().getId(),
				sala.getAbertura() + " – " + sala.getFechamento(), dias, recursos, recursoIds,
				Formatos.HORA.format(sala.getAbertura()), Formatos.HORA.format(sala.getFechamento()), diasCodigos);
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

}
