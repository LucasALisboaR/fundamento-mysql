package br.com.reserva.servlet;

import java.io.IOException;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import br.com.reserva.model.Sala;
import br.com.reserva.model.TipoRecorrencia;
import br.com.reserva.service.ConsultaService;
import br.com.reserva.service.RegraNegocioException;
import br.com.reserva.service.SerieService;
import br.com.reserva.service.dto.ModoDeCriacao;
import br.com.reserva.service.dto.Ocorrencia;
import br.com.reserva.service.dto.OcorrenciaConflitante;
import br.com.reserva.service.dto.PedidoDeSerie;
import br.com.reserva.service.dto.PreviaDaSerie;
import br.com.reserva.servlet.view.OcorrenciaNaTela;

@WebServlet("/series")
public class SerieServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;

	private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");
	private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("EEE, dd/MM/yyyy", PT_BR);
	private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

	private final SerieService serieService = new SerieService(Clock.systemUTC());
	private final ConsultaService consulta = new ConsultaService();

	@Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		String acao = req.getParameter("acao");
		try {
			PedidoDeSerie pedido = lerPedido(req);
			if ("criar".equals(acao)) {
				criar(req, resp, pedido);
			} else {
				mostrarPrevia(req, resp, pedido);
			}
		} catch (RegraNegocioException e) {
			Mensagens.erro(req, e.getMessage());
			resp.sendRedirect(voltarParaAgenda(req));
		}
	}

	private void criar(HttpServletRequest req, HttpServletResponse resp, PedidoDeSerie pedido)
			throws ServletException, IOException {
		ModoDeCriacao modo = "SO_LIVRES".equals(req.getParameter("modo")) ? ModoDeCriacao.SO_LIVRES
				: ModoDeCriacao.TUDO_OU_NADA;
		try {
			PreviaDaSerie criada = serieService.criar(pedido, modo, UsuarioLogado.de(req));
			int quantidade = criada.livres().size();
			Mensagens.sucesso(req, quantidade == 1 ? "Série criada com 1 reserva."
					: "Série criada com " + quantidade + " reservas.");
			resp.sendRedirect(voltarParaAgenda(req));
		} catch (RegraNegocioException e) {
			req.setAttribute("mensagemErro", e.getMessage() + " Confira a situação atualizada abaixo.");
			mostrarPrevia(req, resp, pedido);
		}
	}

	private void mostrarPrevia(HttpServletRequest req, HttpServletResponse resp, PedidoDeSerie pedido)
			throws ServletException, IOException {
		PreviaDaSerie previa = serieService.previa(pedido, UsuarioLogado.de(req));
		Sala sala = consulta.buscarSala(pedido.salaId());

		List<Ocorrencia> todas = new ArrayList<>(previa.livres());
		previa.conflitantes().forEach(c -> todas.add(c.ocorrencia()));
		todas.sort(Comparator.comparing(Ocorrencia::inicio));

		List<OcorrenciaNaTela> ocorrencias = new ArrayList<>();
		for (Ocorrencia ocorrencia : todas) {
			ocorrencias.add(paraTela(sala, ocorrencia, motivo(previa, ocorrencia)));
		}

		req.setAttribute("sala", sala);
		req.setAttribute("ocorrencias", ocorrencias);
		req.setAttribute("quantidadeLivres", previa.livres().size());
		req.setAttribute("quantidadeConflitantes", previa.conflitantes().size());
		req.setAttribute("diasEscolhidos", diasPorExtenso(pedido.diasSemana()));
		req.getRequestDispatcher("/WEB-INF/jsp/serie-previa.jsp").forward(req, resp);
	}

	private String motivo(PreviaDaSerie previa, Ocorrencia ocorrencia) {
		return previa.conflitantes().stream().filter(c -> c.ocorrencia().equals(ocorrencia))
				.map(OcorrenciaConflitante::motivo).findFirst().orElse(null);
	}

	private OcorrenciaNaTela paraTela(Sala sala, Ocorrencia ocorrencia, String motivo) {
		ZonedDateTime inicio = ocorrencia.inicio().atZone(sala.getFuso());
		ZonedDateTime fim = ocorrencia.fim().atZone(sala.getFuso());
		return new OcorrenciaNaTela(DIA.format(inicio), HORA.format(inicio) + " – " + HORA.format(fim), motivo);
	}

	private String diasPorExtenso(Set<DayOfWeek> dias) {
		List<String> nomes = new ArrayList<>();
		for (DayOfWeek dia : DayOfWeek.values()) {
			if (dias.contains(dia)) {
				nomes.add(dia.getDisplayName(TextStyle.SHORT, PT_BR));
			}
		}
		return String.join(", ", nomes);
	}

	private PedidoDeSerie lerPedido(HttpServletRequest req) {
		Long salaId = Parametros.id(req.getParameter("salaId"), "A sala não existe.");
		String titulo = Parametros.textoObrigatorio(req.getParameter("titulo"), "Informe o título da reserva.");
		Integer participantes = Parametros.obrigatorio(
				Parametros.inteiroOpcional(req.getParameter("participantes"), "Informe o número de participantes."),
				"Informe o número de participantes.");
		LocalDate dataInicio = Parametros.obrigatorio(Parametros.dataOpcional(req.getParameter("data")),
				"Informe o dia da primeira reserva.");
		LocalDate dataFim = Parametros.obrigatorio(Parametros.dataOpcional(req.getParameter("dataFim")),
				"Informe até quando a reserva se repete.");
		TipoRecorrencia tipo = lerTipo(req.getParameter("tipo"));
		Set<DayOfWeek> dias = tipo == TipoRecorrencia.SEMANAL
				? Parametros.diasDaSemana(req.getParameterValues("diasSemana"))
				: Set.of();

		return new PedidoDeSerie(salaId, titulo, participantes, dataInicio, dataFim,
				Parametros.obrigatorio(Parametros.horaOpcional(req.getParameter("inicio")), "Horário inválido."),
				Parametros.obrigatorio(Parametros.horaOpcional(req.getParameter("fim")), "Horário inválido."),
				tipo, dias);
	}

	private TipoRecorrencia lerTipo(String texto) {
		try {
			return TipoRecorrencia.valueOf(texto);
		} catch (IllegalArgumentException | NullPointerException e) {
			throw new RegraNegocioException("Escolha a frequência da repetição.");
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
