package br.com.reserva.serie;

import java.util.Optional;

import javax.persistence.LockModeType;

import org.hibernate.Session;

public class SerieReservaDAO {

	/** Trava a linha da série: ponto de fila para cancelar ocorrências com escopo (RN13). */
	public Optional<SerieReserva> buscaUmETravaSerie(Session session, Long id) {
		return Optional.ofNullable(session.find(SerieReserva.class, id, LockModeType.PESSIMISTIC_WRITE));
	}
}
