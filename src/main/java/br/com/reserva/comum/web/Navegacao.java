package br.com.reserva.comum.web;

import java.time.LocalDate;

import javax.servlet.http.HttpServletRequest;

/* Endereços de volta usados depois de um POST (padrão PRG). */
public final class Navegacao {

	private Navegacao() {
	}

	public static String agenda(HttpServletRequest req, Long salaId, LocalDate dia) {
		return req.getContextPath() + "/agenda?salaId=" + salaId + "&data=" + dia;
	}

	/** Volta para a agenda da sala e do dia que vieram no formulário; sem eles, para a agenda padrão. */
	public static String agendaDoFormulario(HttpServletRequest req) {
		try {
			return agenda(req, Long.valueOf(req.getParameter("salaId")), LocalDate.parse(req.getParameter("data")));
		} catch (RuntimeException e) {
			return req.getContextPath() + "/agenda";
		}
	}
}
