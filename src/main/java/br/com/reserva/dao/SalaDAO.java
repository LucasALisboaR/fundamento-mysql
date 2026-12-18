package br.com.reserva.dao;

import java.util.List;

import javax.persistence.LockModeType;

import org.hibernate.Session;

import br.com.reserva.model.Sala;

public class SalaDAO {

	public Sala buscaUmETravaSala(Session session, Long id) {
		// trava a sala enquanto uma reserva esta sendo criada
		return session.find(Sala.class, id, LockModeType.PESSIMISTIC_WRITE);
	}

	public Sala buscarPorId(Session session, Long id) {
		return session.find(Sala.class, id);
	}

	public List<Sala> listarTodasAtivas(Session session) {
		return session.createQuery("SELECT s FROM Sala s WHERE s.ativa = true ORDER BY s.nome", Sala.class).list();
	}
	
	public List<Sala> listarTodas(Session session) {
		return session.createQuery("SELECT s FROM Sala s ORDER BY s.nome", Sala.class).list();
	}

	public List<Sala> buscarPorCapacidadeMinima(Session session, int capacidadeMinima) {
		return session
				.createQuery("SELECT s FROM Sala s WHERE s.capacidade >= :capacidadeMinima ORDER BY s.nome", Sala.class)
				.setParameter("capacidadeMinima", capacidadeMinima).list();
	}

}
