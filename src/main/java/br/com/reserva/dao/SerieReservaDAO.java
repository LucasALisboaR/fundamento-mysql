package br.com.reserva.dao;

import javax.persistence.LockModeType;

import org.hibernate.Session;

import br.com.reserva.model.SerieReserva;

public class SerieReservaDAO {

	public SerieReserva buscaUmETravaSerie(Session session, Long id) {
		return session.find(SerieReserva.class, id, LockModeType.PESSIMISTIC_WRITE);
	}
}
