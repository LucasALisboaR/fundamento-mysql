package br.com.reserva.dao;

import javax.persistence.LockModeType;

import org.hibernate.Session;

import br.com.reserva.model.Sala;

public class SalaDAO {

	public Sala buscaUmETravaSala(Session session, Long id) {

		return session.find(Sala.class, id, LockModeType.PESSIMISTIC_WRITE);
	}

}
