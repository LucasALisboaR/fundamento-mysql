package br.com.reserva.minhasreservas;

import java.io.IOException;
import java.time.Clock;
import java.util.List;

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
import br.com.reserva.reserva.Reserva;
import br.com.reserva.reserva.ReservaService;
import br.com.reserva.serie.EscopoDaSerie;
import br.com.reserva.serie.SerieService;
import br.com.reserva.usuario.Usuario;

@WebServlet("/minhas-reservas")
public class MinhasReservasServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;

	private final ConsultaService consulta = new ConsultaService();
	private final ReservaService reservaService = new ReservaService(Clock.systemUTC());
	private final SerieService serieService = new SerieService(Clock.systemUTC());
	private final MontadorDeMinhasReservas montador = new MontadorDeMinhasReservas(Clock.systemUTC());

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		Mensagens.entregarNaPagina(req);
		List<Reserva> proximas = consulta.listarProximasDoUsuario(UsuarioLogado.de(req), montador.agora());
		req.setAttribute("reservas", montador.montar(proximas));
		req.getRequestDispatcher("/WEB-INF/jsp/minhas-reservas.jsp").forward(req, resp);
	}

	@Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
		Usuario usuario = UsuarioLogado.de(req);
		try {
			Long reservaId = Parametros.id(req.getParameter("reservaId"), "Reserva inválida.");
			switch (String.valueOf(req.getParameter("acao"))) {
			case "cancelar" -> {
				List<Reserva> canceladas = serieService.cancelar(reservaId, lerEscopo(req), usuario);
				Mensagens.sucesso(req, canceladas.size() == 1 ? "Reserva cancelada."
						: canceladas.size() + " reservas canceladas.");
			}
			case "checkin" -> {
				reservaService.fazerCheckin(reservaId, usuario);
				Mensagens.sucesso(req, "Check-in feito. Boa reunião!");
			}
			default -> throw new RegraNegocioException("Ação desconhecida.");
			}
		} catch (RegraNegocioException e) {
			Mensagens.erro(req, e.getMessage());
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
