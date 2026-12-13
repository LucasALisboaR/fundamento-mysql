package br.com.reserva.sala;

import java.util.List;
import java.util.Optional;

import javax.persistence.LockModeType;

import org.hibernate.Session;

public class SalaDAO {

	/** Trava a linha da sala (PESSIMISTIC_WRITE): ponto de fila para criar/editar reservas nela. */
	public Optional<Sala> buscaUmETravaSala(Session session, Long id) {
		return Optional.ofNullable(session.find(Sala.class, id, LockModeType.PESSIMISTIC_WRITE));
	}

	public Optional<Sala> buscarPorId(Session session, Long id) {
		return Optional.ofNullable(session.find(Sala.class, id));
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
