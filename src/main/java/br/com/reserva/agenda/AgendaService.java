package br.com.reserva.agenda;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import br.com.reserva.bloqueio.BloqueioDAO;
import br.com.reserva.comum.Intervalo;
import br.com.reserva.comum.Transacao;
import br.com.reserva.reserva.ReservaDAO;
import br.com.reserva.sala.Sala;
import br.com.reserva.sala.SalaDAO;

/* Leitura da agenda: uma Session, sem transação, para a tela inteira. */
public class AgendaService {

	private final Clock clock;

	private final SalaDAO salaDAO = new SalaDAO();
	private final ReservaDAO reservaDAO = new ReservaDAO();
	private final BloqueioDAO bloqueioDAO = new BloqueioDAO();

	public AgendaService(Clock clock) {
		this.clock = clock;
	}

	/**
	 * @param salaId sala pedida; null ou inexistente = a primeira em ordem alfabética
	 * @param dia    dia pedido; null = hoje, no fuso da sala
	 */
	public AgendaDoDia carregar(Long salaId, LocalDate dia) {
		return Transacao.ler(session -> {
			List<Sala> salas = salaDAO.listarTodas(session);
			if (salas.isEmpty()) {
				return new AgendaDoDia(salas, null, dia, List.of(), List.of());
			}

			Sala sala = salas.stream().filter(s -> s.getId().equals(salaId)).findFirst().orElse(salas.get(0));
			LocalDate diaEscolhido = dia != null ? dia : sala.hoje(clock);
			// O "dia" é [00:00, 00:00 do dia seguinte) no fuso da sala, não em UTC.
			Intervalo periodo = sala.dia(diaEscolhido);

			return new AgendaDoDia(salas, sala, diaEscolhido,
					reservaDAO.buscarDaSalaNoPeriodo(session, sala.getId(), periodo.inicio(), periodo.fim()),
					bloqueioDAO.buscarNoPeriodo(session, sala.getId(), periodo.inicio(), periodo.fim()));
		});
	}
}
