package br.com.reserva.reserva;

import java.util.Optional;

import org.hibernate.Session;

import br.com.reserva.bloqueio.BloqueioDAO;

public class Disponibilidade {

	public enum Impedimento {
		BLOQUEIO, CONFLITO
	}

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
