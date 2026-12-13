package br.com.reserva.relatorio;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.hibernate.Session;

import br.com.reserva.comum.HibernateUtils;
import br.com.reserva.comum.RegraNegocioException;
import br.com.reserva.reserva.ReservaDAO;
import br.com.reserva.reserva.StatusReserva;
import br.com.reserva.sala.Sala;
import br.com.reserva.sala.SalaDAO;
import br.com.reserva.usuario.Perfil;
import br.com.reserva.usuario.Usuario;

public class RelatorioService {

	private final SalaDAO salaDAO = new SalaDAO();
	private final ReservaDAO reservaDAO = new ReservaDAO();

	public List<ResumoDaSala> resumirSalas(LocalDate de, LocalDate ate, Usuario usuario) {
		if (usuario == null || usuario.getPerfil() != Perfil.ADMINISTRADOR) {
			throw new RegraNegocioException("Apenas administradores podem ver relatórios.");
		}
		if (de == null || ate == null) {
			throw new RegraNegocioException("Informe o período.");
		}
		if (ate.isBefore(de)) {
			throw new RegraNegocioException("A data final deve ser igual ou posterior à inicial.");
		}

		try (Session session = HibernateUtils.getSessionFactory().openSession()) {
			List<ResumoDaSala> resumos = new ArrayList<>();
			for (Sala sala : salaDAO.listarTodas(session)) {
				Instant inicio = de.atStartOfDay(sala.getFuso()).toInstant();
				Instant fim = ate.plusDays(1).atStartOfDay(sala.getFuso()).toInstant();

				Map<StatusReserva, Long> quantidadePorStatus = new EnumMap<>(StatusReserva.class);
				for (Object[] linha : reservaDAO.contarPorStatusNoPeriodo(session, sala.getId(), inicio, fim)) {
					quantidadePorStatus.put((StatusReserva) linha[0], (Long) linha[1]);
				}
				resumos.add(new ResumoDaSala(sala, quantidadePorStatus));
			}
			return resumos;
		}
	}
}
