package br.com.reserva.minhasreservas.servlets;

import java.io.IOException;
import java.time.Clock;
import java.util.List;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import br.com.reserva.comum.excecoes.RegraNegocioException;
import br.com.reserva.comum.web.Mensagens;
import br.com.reserva.comum.web.Parametros;
import br.com.reserva.comum.web.UsuarioLogado;
import br.com.reserva.minhasreservas.MinhasReservasService;
import br.com.reserva.minhasreservas.MontadorDeMinhasReservas;
import br.com.reserva.reserva.Reserva;
import br.com.reserva.serie.enums.EscopoDaSerie;
import br.com.reserva.usuario.Usuario;

@WebServlet("/minhas-reservas")
public class MinhasReservasServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;

	private final MinhasReservasService minhasReservas = new MinhasReservasService(Clock.systemUTC());
	private final MontadorDeMinhasReservas montador = new MontadorDeMinhasReservas(Clock.systemUTC());

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		Mensagens.entregarNaPagina(req);
		req.setAttribute("reservas", montador.montar(minhasReservas.listarProximas(UsuarioLogado.de(req))));
		req.getRequestDispatcher("/WEB-INF/jsp/minhas-reservas.jsp").forward(req, resp);
	}

	@Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
		Usuario usuario = UsuarioLogado.de(req);
		try {
			Long reservaId = Parametros.id(req.getParameter("reservaId"), "Reserva inválida.");
			switch (String.valueOf(req.getParameter("acao"))) {
			case "cancelar" -> {
				List<Reserva> canceladas = minhasReservas.cancelar(reservaId, lerEscopo(req), usuario);
				Mensagens.sucesso(req,
						canceladas.size() == 1 ? "Reserva cancelada." : canceladas.size() + " reservas canceladas.");
			}
			case "checkin" -> {
				minhasReservas.fazerCheckin(reservaId, usuario);
				Mensagens.sucesso(req, "Check-in feito. Boa reunião!");
			}
			default -> throw new RegraNegocioException("Ação desconhecida.");
			}
		} catch (RegraNegocioException e) {
			Mensagens.erro(req, e);
		}
		resp.sendRedirect(req.getContextPath() + "/minhas-reservas");
	}

	static EscopoDaSerie lerEscopo(HttpServletRequest req) {
		String texto = req.getParameter("escopo");
		if (Parametros.vazio(texto)) {
			return EscopoDaSerie.SO_ESTA;
		}
		try {
			return EscopoDaSerie.valueOf(texto);
		} catch (IllegalArgumentException e) {
			throw new RegraNegocioException("Escolha quais reservas da série devem ser alteradas.");
		}
	}
}
