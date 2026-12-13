package br.com.reserva.serie;

import javax.persistence.LockModeType;

import org.hibernate.Session;

public class SerieReservaDAO {

	public SerieReserva buscaUmETravaSerie(Session session, Long id) {
		return session.find(SerieReserva.class, id, LockModeType.PESSIMISTIC_WRITE);
	}
}
