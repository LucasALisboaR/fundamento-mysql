package br.com.reserva.bloqueio;

import java.io.IOException;
import java.time.Clock;
import java.time.ZonedDateTime;
import java.util.List;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import br.com.reserva.comum.RegraNegocioException;
import br.com.reserva.comum.web.Formatos;
import br.com.reserva.comum.web.Mensagens;
import br.com.reserva.comum.web.Navegacao;
import br.com.reserva.comum.web.Parametros;
import br.com.reserva.comum.web.UsuarioLogado;
import br.com.reserva.reserva.Reserva;
import br.com.reserva.sala.Sala;
import br.com.reserva.sala.SalaService;

/*
 * RN14. acao=previa mostra as reservas afetadas (só leitura); acao=confirmar
 * bloqueia e volta para a agenda da sala. Início e fim chegam como
 * datetime-local e são lidos no fuso da sala pelo BloqueioService.
 */
@WebServlet("/admin/bloqueios")
public class BloqueioServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;

	private final BloqueioService bloqueioService = new BloqueioService(Clock.systemUTC());
	private final SalaService salaService = new SalaService();

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		Mensagens.entregarNaPagina(req);
		mostrarFormulario(req, resp);
	}

	@Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		try {
			PedidoDeBloqueio pedido = lerPedido(req);
			if ("confirmar".equals(req.getParameter("acao"))) {
				confirmar(req, resp, pedido);
			} else {
				mostrarPrevia(req, resp, pedido);
			}
		} catch (RegraNegocioException e) {
			req.setAttribute("mensagemErro", e.getMessage());
			mostrarFormulario(req, resp);
		}
	}

	private void mostrarPrevia(HttpServletRequest req, HttpServletResponse resp, PedidoDeBloqueio pedido)
			throws ServletException, IOException {
		ReservasAfetadas previa = bloqueioService.previa(pedido, UsuarioLogado.de(req));
		req.setAttribute("previa", true);
		req.setAttribute("salaEscolhida", previa.sala());
		req.setAttribute("periodo", periodo(pedido));
		req.setAttribute("afetadas", paraTela(previa.sala(), previa.reservas()));
		mostrarFormulario(req, resp);
	}

	private void confirmar(HttpServletRequest req, HttpServletResponse resp, PedidoDeBloqueio pedido)
			throws IOException {
		ReservasAfetadas resultado = bloqueioService.bloquear(pedido, UsuarioLogado.de(req));
		int quantidade = resultado.reservas().size();
		String afetadas = quantidade == 0 ? "Nenhuma reserva foi afetada."
				: quantidade == 1 ? "1 reserva foi cancelada e o dono, notificado."
						: quantidade + " reservas foram canceladas e os donos, notificados.";
		Mensagens.sucesso(req, resultado.sala().getNome() + " bloqueada de " + periodo(pedido) + ". " + afetadas);
		resp.sendRedirect(Navegacao.agenda(req, resultado.sala().getId(), pedido.inicio().toLocalDate()));
	}

	private void mostrarFormulario(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		req.setAttribute("salas", salaService.listarTodas());
		req.getRequestDispatcher("/WEB-INF/jsp/bloqueio.jsp").forward(req, resp);
	}

	private List<ReservaAfetada> paraTela(Sala sala, List<Reserva> reservas) {
		return reservas.stream().map(r -> {
			ZonedDateTime inicio = sala.local(r.getInicioUtc());
			ZonedDateTime fim = sala.local(r.getFimUtc());
			return new ReservaAfetada(r.getTitulo(), r.getUsuario().getNome(), Formatos.DIA.format(inicio),
					Formatos.horario(inicio, fim));
		}).toList();
	}

	private String periodo(PedidoDeBloqueio pedido) {
		return Formatos.DIA_E_HORA.format(pedido.inicio()) + " a " + Formatos.DIA_E_HORA.format(pedido.fim());
	}

	private PedidoDeBloqueio lerPedido(HttpServletRequest req) {
		String motivo = req.getParameter("motivo");
		return new PedidoDeBloqueio(Parametros.id(req.getParameter("salaId"), "Escolha a sala."),
				Parametros.obrigatorio(Parametros.dataHoraOpcional(req.getParameter("inicio")),
						"Informe o início do bloqueio."),
				Parametros.obrigatorio(Parametros.dataHoraOpcional(req.getParameter("fim")),
						"Informe o fim do bloqueio."),
				motivo == null ? null : motivo.trim());
	}
}
