package br.com.reserva.relatorio;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import br.com.reserva.comum.AcessoNegadoException;
import br.com.reserva.comum.RegraNegocioException;
import br.com.reserva.comum.Transacao;
import br.com.reserva.reserva.ReservaDAO;
import br.com.reserva.reserva.StatusReserva;
import br.com.reserva.sala.Sala;
import br.com.reserva.sala.SalaDAO;
import br.com.reserva.usuario.Usuario;

public class RelatorioService {

	private final SalaDAO salaDAO = new SalaDAO();
	private final ReservaDAO reservaDAO = new ReservaDAO();

	public List<ResumoDaSala> resumirSalas(LocalDate de, LocalDate ate, Usuario usuario) {
		if (usuario == null || !usuario.ehAdministrador()) {
			throw new AcessoNegadoException("Apenas administradores podem ver relatórios.");
		}
		if (de == null || ate == null) {
			throw new RegraNegocioException("Informe o período.");
		}
		if (ate.isBefore(de)) {
			throw new RegraNegocioException("A data final deve ser igual ou posterior à inicial.");
		}

		return Transacao.ler(session -> {
			List<ResumoDaSala> resumos = new ArrayList<>();
			for (Sala sala : salaDAO.listarTodas(session)) {
				// [de 00:00, ate + 1 00:00) no fuso da sala, filtrado pelo início da reserva.
				Instant inicio = sala.inicioDoDia(de);
				Instant fim = sala.inicioDoDia(ate.plusDays(1));

				Map<StatusReserva, Long> quantidadePorStatus = new EnumMap<>(StatusReserva.class);
				for (Object[] linha : reservaDAO.contarPorStatusNoPeriodo(session, sala.getId(), inicio, fim)) {
					quantidadePorStatus.put((StatusReserva) linha[0], (Long) linha[1]);
				}
				resumos.add(new ResumoDaSala(sala, quantidadePorStatus));
			}
			return resumos;
		});
	}
}
