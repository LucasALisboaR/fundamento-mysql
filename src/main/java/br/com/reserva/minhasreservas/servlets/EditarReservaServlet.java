package br.com.reserva.minhasreservas.servlets;

import java.io.IOException;
import java.time.Clock;
import java.util.List;
import java.util.Optional;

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
import br.com.reserva.minhasreservas.MinhasReservasService;
import br.com.reserva.minhasreservas.MontadorDeMinhasReservas;
import br.com.reserva.minhasreservas.records.AlteracaoDeReserva;
import br.com.reserva.minhasreservas.records.ReservaEmEdicao;
import br.com.reserva.minhasreservas.records.ResultadoDaAlteracao;
import br.com.reserva.reserva.Reserva;
import br.com.reserva.sala.SalaService;
import br.com.reserva.serie.records.OcorrenciaNaTela;

@WebServlet("/minhas-reservas/editar")
public class EditarReservaServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;

	private final MinhasReservasService minhasReservas = new MinhasReservasService(Clock.systemUTC());
	private final SalaService salaService = new SalaService(Clock.systemUTC());
	private final MontadorDeMinhasReservas montador = new MontadorDeMinhasReservas(Clock.systemUTC());

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		Optional<Reserva> reserva = buscarAlteravel(req);
		if (reserva.isEmpty()) {
			naoPodeMaisAlterar(req, resp);
			return;
		}
		mostrarFormulario(req, resp, montador.emEdicao(reserva.get()));
	}

	@Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		Optional<Reserva> encontrada = buscarAlteravel(req);
		if (encontrada.isEmpty()) {
			naoPodeMaisAlterar(req, resp);
			return;
		}
		ReservaEmEdicao reserva = montador.emEdicao(encontrada.get());

		try {
			ResultadoDaAlteracao resultado = minhasReservas.alterar(lerAlteracao(req, reserva), UsuarioLogado.de(req));
			if (resultado.temConflito()) {
				mostrarConflitos(req, resp, reserva, resultado);
				return;
			}
			int quantidade = resultado.quantidade();
			Mensagens.sucesso(req, quantidade == 1 ? "Reserva alterada." : quantidade + " reservas alteradas.");
			resp.sendRedirect(req.getContextPath() + "/minhas-reservas");
		} catch (RegraNegocioException e) {
			Mensagens.erroNaPagina(req, e);
			mostrarFormulario(req, resp, reserva);
		}
	}

	private AlteracaoDeReserva lerAlteracao(HttpServletRequest req, ReservaEmEdicao reserva) {
		Long salaId = Parametros.id(req.getParameter("salaId"), "Escolha a sala.");
		return new AlteracaoDeReserva(reserva.id(), salaId, req.getParameter("titulo"),
				reserva.deSerie() ? null : Parametros.dataOpcional(req.getParameter("data")),
				Parametros.obrigatorio(Parametros.horaOpcional(req.getParameter("inicio")),
						"Informe o horário de início."),
				Parametros.obrigatorio(Parametros.horaOpcional(req.getParameter("fim")), "Informe o horário de fim."),
				reserva.deSerie() ? MinhasReservasServlet.lerEscopo(req) : null);
	}

	private Optional<Reserva> buscarAlteravel(HttpServletRequest req) {
		Long id = Parametros.idOuNulo(req.getParameter("id"));
		return id == null ? Optional.empty() : minhasReservas.buscarAlteravel(UsuarioLogado.de(req), id);
	}

	private void naoPodeMaisAlterar(HttpServletRequest req, HttpServletResponse resp) throws IOException {
		Mensagens.erro(req, "Esta reserva não pode mais ser alterada.");
		resp.sendRedirect(req.getContextPath() + "/minhas-reservas");
	}

	private void mostrarConflitos(HttpServletRequest req, HttpServletResponse resp, ReservaEmEdicao reserva,
			ResultadoDaAlteracao conflito) throws ServletException, IOException {
		List<OcorrenciaNaTela> conflitos = conflito.conflitantes().stream()
				.map(c -> OcorrenciaNaTela.de(conflito.sala(), c.ocorrencia(), c.motivo())).toList();
		req.setAttribute("conflitos", conflitos);
		req.setAttribute("mensagemErro", "Nada foi alterado: " + conflitos.size()
				+ (conflitos.size() == 1 ? " ocorrência entraria" : " ocorrências entrariam") + " em conflito.");
		mostrarFormulario(req, resp, reserva);
	}

	private void mostrarFormulario(HttpServletRequest req, HttpServletResponse resp, ReservaEmEdicao reserva)
			throws ServletException, IOException {
		req.setAttribute("reserva", reserva);
		req.setAttribute("salas", salaService.listarTodas());
		req.setAttribute("horarios", Formatos.horariosDoDia());
		req.getRequestDispatcher("/WEB-INF/jsp/editar-reserva.jsp").forward(req, resp);
	}
}
