package br.com.reserva.reserva.servlets;

import java.io.IOException;
import java.time.Clock;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import br.com.reserva.comum.excecoes.RegraNegocioException;
import br.com.reserva.comum.web.Mensagens;
import br.com.reserva.comum.web.Navegacao;
import br.com.reserva.comum.web.Parametros;
import br.com.reserva.comum.web.UsuarioLogado;
import br.com.reserva.reserva.ReservaService;
import br.com.reserva.reserva.records.PedidoDeReserva;
import br.com.reserva.usuario.Usuario;

@WebServlet("/reservas")
public class ReservaAcaoServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;

	private final ReservaService reservaService = new ReservaService(Clock.systemUTC());

	@Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
		Usuario usuario = UsuarioLogado.de(req);
		try {
			switch (String.valueOf(req.getParameter("acao"))) {
			case "reservar" -> {
				reservaService.reservar(lerPedido(req), usuario);
				Mensagens.sucesso(req, "Reserva criada.");
			}
			case "cancelar" -> {
				reservaService.cancelar(Parametros.id(req.getParameter("reservaId"), "Registro inválido."), usuario);
				Mensagens.sucesso(req, "Reserva cancelada.");
			}
			case "checkin" -> {
				reservaService.fazerCheckin(Parametros.id(req.getParameter("reservaId"), "Registro inválido."),
						usuario);
				Mensagens.sucesso(req, "Check-in feito. Boa reunião!");
			}
			default -> throw new RegraNegocioException("Ação desconhecida.");
			}
		} catch (RegraNegocioException e) {
			Mensagens.erro(req, e);
		}
		resp.sendRedirect(Navegacao.agendaDoFormulario(req));
	}

	private PedidoDeReserva lerPedido(HttpServletRequest req) {
		return new PedidoDeReserva(Parametros.id(req.getParameter("salaId"), "A sala não existe."),
				req.getParameter("titulo"),
				Parametros.obrigatorio(Parametros.inteiroOpcional(req.getParameter("participantes"),
						"Informe o número de participantes."), "Informe o número de participantes."),
				Parametros.obrigatorio(Parametros.dataOpcional(req.getParameter("data")), "Data inválida."),
				Parametros.obrigatorio(Parametros.horaOpcional(req.getParameter("inicio")), "Horário inválido."),
				Parametros.obrigatorio(Parametros.horaOpcional(req.getParameter("fim")), "Horário inválido."));
	}
}
