package br.com.reserva.service;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import org.hibernate.Session;

import br.com.config.HibernateUtils;
import br.com.reserva.dao.RecursoDAO;
import br.com.reserva.dao.SalaDAO;
import br.com.reserva.model.Recurso;
import br.com.reserva.model.Sala;
import br.com.reserva.service.dto.SalaEncontrada;

public class BuscaService {
	private final RecursoDAO recursoDAO = new RecursoDAO();
	private final SalaDAO salaDAO = new SalaDAO();
	
	public BuscaService() {
	}

	public List<SalaEncontrada> buscaSalas(Set<Long> recursoIds, Integer capacidadeMinima) {
		try (Session session = openSession()) {
			Set<Long> idsPedidos = recursoIds != null ? recursoIds : Set.of();
			int capacidade = capacidadeMinima != null ? capacidadeMinima : 0;


			List<Recurso> pedidos = recursoDAO.buscarPorIds(session, idsPedidos);
			List<Sala> salas = salaDAO.buscarPorCapacidadeMinima(session, capacidade);
			List<SalaEncontrada> encontradas = new ArrayList<>();

			for (Sala sala : salas) {

				List<String> faltando = new ArrayList<>();
				for (Recurso pedido : pedidos) {
					boolean salaTem = sala.getRecursos().stream().anyMatch(r -> r.getId().equals(pedido.getId()));
					if (!salaTem) {
						faltando.add(pedido.getNome());
					}
				}
				encontradas.add(new SalaEncontrada(sala, faltando));
			}

			encontradas.sort((a, b) -> {
			    int cmp = Integer.compare(a.recursosFaltando().size(), b.recursosFaltando().size());
			    if (cmp != 0) return cmp;
			    return a.sala().getNome().compareTo(b.sala().getNome());
			});

			return encontradas;
		}
	}


	private Session openSession() {
		return HibernateUtils.getSessionFactory().openSession();
	}
}
