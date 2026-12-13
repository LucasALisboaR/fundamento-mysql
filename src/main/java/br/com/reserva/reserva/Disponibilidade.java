package br.com.reserva.reserva;

import java.util.Optional;

import org.hibernate.Session;

import br.com.reserva.bloqueio.BloqueioDAO;

/*
 * O que impede uma reserva JÁ VALIDADA (RegrasDeReserva) de ocupar o horário:
 * um bloqueio administrativo (RN14) ou outra reserva ativa (RN02/RN10).
 *
 * É a mesma sequência para reservar, editar, montar série e buscar sala; cada
 * um traduz o impedimento na própria mensagem. Para reservar/editar com
 * segurança, quem chama já travou a sala de destino antes (lock pessimista).
 */
public class Disponibilidade {

	public enum Impedimento { BLOQUEIO, CONFLITO }

	private final BloqueioDAO bloqueioDAO = new BloqueioDAO();
	private final ReservaDAO reservaDAO = new ReservaDAO();

	public Optional<Impedimento> impedimento(Session session, Reserva reserva) {
		if (bloqueioDAO.existeBloqueio(session, reserva.getSala().getId(), reserva.getInicioUtc(),
				reserva.getFimUtc())) {
			return Optional.of(Impedimento.BLOQUEIO);
		}
		if (reservaDAO.existeConflito(session, reserva)) {
			return Optional.of(Impedimento.CONFLITO);
		}
		return Optional.empty();
	}
}
