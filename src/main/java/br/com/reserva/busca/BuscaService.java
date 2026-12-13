package br.com.reserva.busca;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import org.hibernate.Session;

import br.com.reserva.comum.RegraNegocioException;
import br.com.reserva.comum.Transacao;
import br.com.reserva.recurso.Recurso;
import br.com.reserva.recurso.RecursoDAO;
import br.com.reserva.reserva.Reserva;
import br.com.reserva.reserva.Disponibilidade;
import br.com.reserva.reserva.RegrasDeReserva;
import br.com.reserva.reserva.StatusReserva;
import br.com.reserva.sala.Sala;
import br.com.reserva.sala.SalaDAO;

public class BuscaService {
	private final RecursoDAO recursoDAO = new RecursoDAO();
	private final SalaDAO salaDAO = new SalaDAO();
	private final Disponibilidade disponibilidade = new Disponibilidade();
	private final RegrasDeReserva regras;

	public BuscaService(Clock clock) {
		this.regras = new RegrasDeReserva(clock);
	}

	public List<SalaEncontrada> buscaSalas(Set<Long> recursoIds, Integer capacidadeMinima, LocalDate dia,
			LocalTime horaInicio, LocalTime horaFim) {
		return Transacao.ler(session -> {
			Set<Long> idsPedidos = recursoIds != null ? recursoIds : Set.of();
			int capacidade = capacidadeMinima != null ? capacidadeMinima : 0;

			boolean temHorario = dia != null || horaInicio != null || horaFim != null;
			if (temHorario && (dia == null || horaInicio == null || horaFim == null)) {
				throw new RegraNegocioException("Para buscar por horário, informe o dia, o início e o fim.");
			}

			if (temHorario && !horaFim.isAfter(horaInicio)) {
				throw new RegraNegocioException("O horário final deve ser depois do horário inicial.");
			}

			List<Recurso> pedidos = recursoDAO.buscarPorIds(session, idsPedidos);
			List<Sala> salas = salaDAO.buscarPorCapacidadeMinima(session, capacidade);
			List<SalaEncontrada> encontradas = new ArrayList<>();

			for (Sala sala : salas) {
				if (temHorario) {
					// O mesmo horário informado vale no fuso de CADA sala.
					Reserva teste = new Reserva("Busca", sala.instante(dia, horaInicio), sala.instante(dia, horaFim),
							Math.max(capacidade, 1),
							StatusReserva.CONFIRMADA, null, sala, null, null);

					if (!estaLivre(session, teste)) {
						continue;
					}
				}

				List<String> faltando = new ArrayList<>();
				for (Recurso pedido : pedidos) {
					boolean salaTem = sala.getRecursos().stream().anyMatch(r -> r.getId().equals(pedido.getId()));
					if (!salaTem) {
						faltando.add(pedido.getNome());
					}
				}
				encontradas.add(new SalaEncontrada(sala, faltando));
			}

			encontradas.sort(Comparator.comparingInt((SalaEncontrada e) -> e.recursosFaltando().size())
					.thenComparing(e -> e.sala().getNome()));
			return encontradas;
		});
	}

	private boolean estaLivre(Session session, Reserva reserva) {
		try {
			regras.validar(reserva);
		} catch (RegraNegocioException e) {
			return false;
		}
		return disponibilidade.impedimento(session, reserva).isEmpty();
	}
}
