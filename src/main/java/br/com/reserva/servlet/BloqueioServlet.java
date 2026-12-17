package br.com.reserva.servlet;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import br.com.reserva.model.Bloqueio;
import br.com.reserva.model.Reserva;
import br.com.reserva.model.Sala;
import br.com.reserva.model.Usuario;
import br.com.reserva.service.BloqueioService;
import br.com.reserva.service.ConsultaService;
import br.com.reserva.service.RegraNegocioException;
import br.com.reserva.servlet.view.BloqueioNaLista;
import br.com.reserva.servlet.view.ReservaAfetada;

@WebServlet("/admin/bloqueios")
public class BloqueioServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;

	private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");
	private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("EEE, dd/MM/yyyy", PT_BR);
	private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");
	private static final DateTimeFormatter DIA_E_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
	private static final DateTimeFormatter DIA_AS_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm");

	private final BloqueioService bloqueioService = new BloqueioService(Clock.systemUTC());
	private final ConsultaService consulta = new ConsultaService();

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		Mensagens.entregarNaPagina(req);
		mostrarFormulario(req, resp);
	}

	@Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		String acao = req.getParameter("acao");
		Usuario usuarioLogado = UsuarioLogado.de(req);

		try {
			switch (acao == null ? "" : acao) {
			case "cancelar":
				Long bloqueioId = Long.valueOf(req.getParameter("bloqueioId"));
				bloqueioService.excluir(bloqueioId, usuarioLogado);
				Mensagens.sucesso(req, "Bloqueio cancelado.");
				resp.sendRedirect(req.getContextPath() + "/admin/bloqueios");
				break;
			default:
				Pedido pedido = lerPedido(req);
				if ("confirmar".equals(req.getParameter("acao"))) {
					confirmar(req, resp, pedido);
				} else {
					mostrarPrevia(req, resp, pedido);
				}
				break;
			}
		} catch (RegraNegocioException e) {
			req.setAttribute("mensagemErro", e.getMessage());
			mostrarFormulario(req, resp);
		}
	}

	private void mostrarPrevia(HttpServletRequest req, HttpServletResponse resp, Pedido pedido)
			throws ServletException, IOException {
		List<Reserva> afetadas = bloqueioService.listarReservasAfetadas(pedido.sala().getId(), pedido.inicio(),
				pedido.fim());
		req.setAttribute("previa", true);
		req.setAttribute("salaEscolhida", pedido.sala());
		req.setAttribute("periodo", periodo(pedido));
		req.setAttribute("afetadas", paraTela(pedido.sala(), afetadas));
		mostrarFormulario(req, resp);
	}

	private void confirmar(HttpServletRequest req, HttpServletResponse resp, Pedido pedido) throws IOException {
		List<Reserva> canceladas = bloqueioService.bloquear(pedido.sala().getId(), pedido.inicio(), pedido.fim(),
				pedido.motivo(), UsuarioLogado.de(req));
		int quantidade = canceladas.size();
		String resultado = quantidade == 0 ? "Nenhuma reserva foi afetada."
				: quantidade == 1 ? "1 reserva foi cancelada e o dono, notificado."
						: quantidade + " reservas foram canceladas e os donos, notificados.";
		Mensagens.sucesso(req, pedido.sala().getNome() + " bloqueada de " + periodo(pedido) + ". " + resultado);
		resp.sendRedirect(req.getContextPath() + "/agenda?salaId=" + pedido.sala().getId() + "&data="
				+ pedido.inicioLocal().toLocalDate());
	}

	private void mostrarFormulario(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		Usuario usuarioLogado = UsuarioLogado.de(req);
		req.setAttribute("salas", consulta.listarSalas());
		req.setAttribute("bloqueios", bloqueiosParaTela(bloqueioService.listarBloqueios(usuarioLogado)));
		req.getRequestDispatcher("/WEB-INF/jsp/bloqueio.jsp").forward(req, resp);
	}

	private List<BloqueioNaLista> bloqueiosParaTela(List<Bloqueio> bloqueios) {
		List<BloqueioNaLista> tela = new ArrayList<>();
		for (Bloqueio bloqueio : bloqueios) {
			Sala sala = bloqueio.getSala();
			String inicio = DIA_AS_HORA.format(bloqueio.getInicioUtc().atZone(sala.getFuso()));
			String fim = DIA_AS_HORA.format(bloqueio.getFimUtc().atZone(sala.getFuso()));
			tela.add(new BloqueioNaLista(bloqueio.getId(), sala.getNome(), inicio + " a " + fim, bloqueio.getMotivo()));
		}
		return tela;
	}

	private List<ReservaAfetada> paraTela(Sala sala, List<Reserva> reservas) {
		List<ReservaAfetada> tela = new ArrayList<>();
		for (Reserva reserva : reservas) {
			ZonedDateTime inicio = reserva.getInicioUtc().atZone(sala.getFuso());
			ZonedDateTime fim = reserva.getFimUtc().atZone(sala.getFuso());
			tela.add(new ReservaAfetada(reserva.getTitulo(), reserva.getUsuario().getNome(), DIA.format(inicio),
					HORA.format(inicio) + " – " + HORA.format(fim)));
		}
		return tela;
	}

	private String periodo(Pedido pedido) {
		return DIA_E_HORA.format(pedido.inicioLocal()) + " a " + DIA_E_HORA.format(pedido.fimLocal());
	}

	private Pedido lerPedido(HttpServletRequest req) {
		Long salaId = Parametros.id(req.getParameter("salaId"), "Escolha a sala.");
		Sala sala = Parametros.obrigatorio(consulta.buscarSala(salaId), "A sala não existe.");
		LocalDateTime inicio = Parametros.obrigatorio(Parametros.dataHoraOpcional(req.getParameter("inicio")),
				"Informe o início do bloqueio.");
		LocalDateTime fim = Parametros.obrigatorio(Parametros.dataHoraOpcional(req.getParameter("fim")),
				"Informe o fim do bloqueio.");
		String motivo = req.getParameter("motivo") == null ? null : req.getParameter("motivo").trim();
		return new Pedido(sala, inicio, fim, motivo);
	}

	private record Pedido(Sala sala, LocalDateTime inicioLocal, LocalDateTime fimLocal, String motivo) {
		Instant inicio() {
			return inicioLocal.atZone(sala.getFuso()).toInstant();
		}

		Instant fim() {
			return fimLocal.atZone(sala.getFuso()).toInstant();
		}
	}
}
