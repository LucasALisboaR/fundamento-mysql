package br.com.reserva.relatorio.servlets;

import java.io.IOException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import br.com.reserva.comum.excecoes.RegraNegocioException;
import br.com.reserva.comum.web.Mensagens;
import br.com.reserva.comum.web.Parametros;
import br.com.reserva.comum.web.UsuarioLogado;
import br.com.reserva.relatorio.LinhaDoRelatorio;
import br.com.reserva.relatorio.RelatorioService;
import br.com.reserva.relatorio.ResumoDaSala;
import br.com.reserva.reserva.enums.StatusReserva;

@WebServlet("/admin/relatorios")
public class RelatorioServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;

	private static final ZoneId FUSO_PADRAO = ZoneId.of("America/Sao_Paulo");

	private final Clock clock = Clock.systemUTC();
	private final RelatorioService relatorioService = new RelatorioService();

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		LocalDate hoje = LocalDate.now(clock.withZone(FUSO_PADRAO));
		String de = Parametros.vazio(req.getParameter("de")) ? hoje.withDayOfMonth(1).toString()
				: req.getParameter("de");
		String ate = Parametros.vazio(req.getParameter("ate")) ? hoje.toString() : req.getParameter("ate");
		req.setAttribute("de", de);
		req.setAttribute("ate", ate);

		try {
			List<ResumoDaSala> resumos = relatorioService.resumirSalas(Parametros.dataOpcional(de),
					Parametros.dataOpcional(ate), UsuarioLogado.de(req));
			req.setAttribute("linhas",
					resumos.stream().map(r -> paraLinha(r.sala().getId(), r.sala().getNome(), r)).toList());
			req.setAttribute("total", paraLinha(null, "Todas as salas", somar(resumos)));
		} catch (RegraNegocioException e) {
			Mensagens.erroNaPagina(req, e);
		}
		req.getRequestDispatcher("/WEB-INF/jsp/relatorios.jsp").forward(req, resp);
	}

	private LinhaDoRelatorio paraLinha(Long salaId, String nome, ResumoDaSala resumo) {
		return new LinhaDoRelatorio(salaId, nome, resumo.quantidade(StatusReserva.CONFIRMADA),
				resumo.quantidade(StatusReserva.EM_USO), resumo.quantidade(StatusReserva.CONCLUIDA),
				resumo.quantidade(StatusReserva.CANCELADA), resumo.quantidade(StatusReserva.NAO_COMPARECEU),
				resumo.total(), porcentagem(resumo.taxaDeNaoComparecimento()));
	}

	private ResumoDaSala somar(List<ResumoDaSala> resumos) {
		Map<StatusReserva, Long> soma = new EnumMap<>(StatusReserva.class);
		for (ResumoDaSala resumo : resumos) {
			resumo.quantidadePorStatus().forEach((status, quantidade) -> soma.merge(status, quantidade, Long::sum));
		}
		return new ResumoDaSala(null, soma);
	}

	private String porcentagem(Integer taxa) {
		return taxa == null ? "—" : taxa + "%";
	}
}
