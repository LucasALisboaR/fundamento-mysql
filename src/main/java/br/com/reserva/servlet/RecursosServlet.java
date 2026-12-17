package br.com.reserva.servlet;

import java.io.IOException;
import java.util.List;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import br.com.reserva.model.Recurso;
import br.com.reserva.model.Usuario;
import br.com.reserva.service.RecursoService;
import br.com.reserva.service.RegraNegocioException;

@WebServlet("/admin/recursos")
public class RecursosServlet extends HttpServlet {
	private static final long serialVersionUID = 1L;

	private final RecursoService recursoService = new RecursoService();

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		Mensagens.entregarNaPagina(request);
		List<Recurso> recursos = recursoService.listar();
		List<Long> idsEmUso = recursoService.listarEmUso();
		request.setAttribute("recursos", recursos);
		request.setAttribute("idsEmUso", idsEmUso);
		request.getRequestDispatcher("/WEB-INF/jsp/recursos.jsp").forward(request, response);
	}

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		Usuario usuarioLogado = UsuarioLogado.de(request);
		String acao = request.getParameter("acao");
		String recId = request.getParameter("recursoId");
		Long recursoId = Long.valueOf(recId);
		
		try {
			switch (acao) {
			case "criar":
				recursoService.criar(request.getParameter("nome"), usuarioLogado);
				concluidoComSucesso(request, response, "Recurso criado com sucesso.");
				break;
			case "alterar":
				recursoService.alterar(recursoId, request.getParameter("nome"), usuarioLogado);
				concluidoComSucesso(request, response, "Recurso alterado com sucesso.");
				break;
			case "excluir":
				recursoService.excluir(recursoId, usuarioLogado);
				concluidoComSucesso(request, response, "Recurso excluido com sucesso.");
				break;
			default:
				throw new RegraNegocioException("Ação inexistente.");
			}
		} catch (Exception e) {
			Mensagens.erro(request, e.getMessage());
			response.sendRedirect(request.getContextPath() + "/admin/recursos");
		}

	}

	private void concluidoComSucesso(HttpServletRequest request, HttpServletResponse response, String mensagem)
			throws IOException {
		Mensagens.sucesso(request, mensagem);
		response.sendRedirect(request.getContextPath() + "/admin/recursos");
	}

}
