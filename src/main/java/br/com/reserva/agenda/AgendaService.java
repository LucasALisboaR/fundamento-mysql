package br.com.reserva.agenda;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import br.com.reserva.agenda.records.AgendaDoDia;
import br.com.reserva.bloqueio.BloqueioDAO;
import br.com.reserva.comum.Intervalo;
import br.com.reserva.comum.Transacao;
import br.com.reserva.reserva.ReservaDAO;
import br.com.reserva.sala.Sala;
import br.com.reserva.sala.SalaDAO;

public class AgendaService {

	private final Clock clock;

	private final SalaDAO salaDAO = new SalaDAO();
	private final ReservaDAO reservaDAO = new ReservaDAO();
	private final BloqueioDAO bloqueioDAO = new BloqueioDAO();

	public AgendaService(Clock clock) {
		this.clock = clock;
	}

	public AgendaDoDia carregar(Long salaId, LocalDate dia) {
		return Transacao.ler(session -> {
			List<Sala> salas = salaDAO.listarTodas(session);
			if (salas.isEmpty()) {
				return new AgendaDoDia(salas, null, dia, List.of(), List.of());
			}

			Sala sala = salas.stream().filter(s -> s.getId().equals(salaId)).findFirst().orElse(salas.get(0));
			LocalDate diaEscolhido = dia != null ? dia : sala.hoje(clock);
			Intervalo periodo = sala.dia(diaEscolhido);

			return new AgendaDoDia(salas, sala, diaEscolhido,
					reservaDAO.buscarDaSalaNoPeriodo(session, sala.getId(), periodo.inicio(), periodo.fim()),
					bloqueioDAO.buscarNoPeriodo(session, sala.getId(), periodo.inicio(), periodo.fim()));
		});
	}
}
