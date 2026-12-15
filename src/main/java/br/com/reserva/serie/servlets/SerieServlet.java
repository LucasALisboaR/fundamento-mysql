package br.com.reserva.serie.servlets;

import java.io.IOException;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import br.com.reserva.comum.excecoes.RegraNegocioException;
import br.com.reserva.comum.web.Formatos;
import br.com.reserva.comum.web.Mensagens;
import br.com.reserva.comum.web.Navegacao;
import br.com.reserva.comum.web.Parametros;
import br.com.reserva.comum.web.UsuarioLogado;
import br.com.reserva.sala.Sala;
import br.com.reserva.sala.SalaService;
import br.com.reserva.serie.SerieService;
import br.com.reserva.serie.enums.ModoDeCriacao;
import br.com.reserva.serie.enums.TipoRecorrencia;
import br.com.reserva.serie.records.Ocorrencia;
import br.com.reserva.serie.records.OcorrenciaNaTela;
import br.com.reserva.serie.records.PedidoDeSerie;
import br.com.reserva.serie.records.PreviaDaSerie;

@WebServlet("/series")
public class SerieServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;

	private final SerieService serieService = new SerieService(Clock.systemUTC());
	private final SalaService salaService = new SalaService(Clock.systemUTC());

	@Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		try {
			PedidoDeSerie pedido = lerPedido(req);
			if ("criar".equals(req.getParameter("acao"))) {
				criar(req, resp, pedido);
			} else {
				mostrarPrevia(req, resp, pedido);
			}
		} catch (RegraNegocioException e) {
			Mensagens.erro(req, e);
			resp.sendRedirect(Navegacao.agendaDoFormulario(req));
		}
	}

	private void criar(HttpServletRequest req, HttpServletResponse resp, PedidoDeSerie pedido)
			throws ServletException, IOException {
		ModoDeCriacao modo = "SO_LIVRES".equals(req.getParameter("modo")) ? ModoDeCriacao.SO_LIVRES
				: ModoDeCriacao.TUDO_OU_NADA;
		try {
			int quantidade = serieService.criar(pedido, modo, UsuarioLogado.de(req)).livres().size();
			Mensagens.sucesso(req,
					quantidade == 1 ? "Série criada com 1 reserva." : "Série criada com " + quantidade + " reservas.");
			resp.sendRedirect(Navegacao.agendaDoFormulario(req));
		} catch (RegraNegocioException e) {
			Mensagens.erroNaPagina(req, e, " Confira a situação atualizada abaixo.");
			mostrarPrevia(req, resp, pedido);
		}
	}

	private void mostrarPrevia(HttpServletRequest req, HttpServletResponse resp, PedidoDeSerie pedido)
			throws ServletException, IOException {
		PreviaDaSerie previa = serieService.previa(pedido, UsuarioLogado.de(req));
		Sala sala = Parametros.obrigatorio(salaService.buscar(pedido.salaId()).orElse(null), "A sala não existe.");

		record Linha(Ocorrencia ocorrencia, String motivo) {
		}
		List<Linha> linhas = new ArrayList<>();
		previa.livres().forEach(o -> linhas.add(new Linha(o, null)));
		previa.conflitantes().forEach(c -> linhas.add(new Linha(c.ocorrencia(), c.motivo())));
		linhas.sort(Comparator.comparing(l -> l.ocorrencia().inicio()));

		req.setAttribute("sala", sala);
		req.setAttribute("ocorrencias",
				linhas.stream().map(l -> OcorrenciaNaTela.de(sala, l.ocorrencia(), l.motivo())).toList());
		req.setAttribute("quantidadeLivres", previa.livres().size());
		req.setAttribute("quantidadeConflitantes", previa.conflitantes().size());
		req.setAttribute("diasEscolhidos", diasPorExtenso(pedido.diasSemana()));
		req.getRequestDispatcher("/WEB-INF/jsp/serie-previa.jsp").forward(req, resp);
	}

	private String diasPorExtenso(Set<DayOfWeek> dias) {
		List<String> nomes = new ArrayList<>();
		for (DayOfWeek dia : DayOfWeek.values()) {
			if (dias.contains(dia)) {
				nomes.add(dia.getDisplayName(TextStyle.SHORT, Formatos.PT_BR));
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
				Parametros.obrigatorio(Parametros.horaOpcional(req.getParameter("fim")), "Horário inválido."), tipo,
				dias);
	}

	private TipoRecorrencia lerTipo(String texto) {
		try {
			return TipoRecorrencia.valueOf(texto);
		} catch (IllegalArgumentException | NullPointerException e) {
			throw new RegraNegocioException("Escolha a frequência da repetição.");
		}
	}
}
