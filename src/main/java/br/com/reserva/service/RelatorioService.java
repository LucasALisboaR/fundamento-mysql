package br.com.reserva.service;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.hibernate.Session;

import br.com.config.HibernateUtils;
import br.com.reserva.dao.ReservaDAO;
import br.com.reserva.dao.SalaDAO;
import br.com.reserva.model.Sala;
import br.com.reserva.model.StatusReserva;
import br.com.reserva.model.Usuario;
import br.com.reserva.service.dto.ResumoDaSala;

public class RelatorioService {

	private final SalaDAO salaDAO = new SalaDAO();
	private final ReservaDAO reservaDAO = new ReservaDAO();

	public List<ResumoDaSala> resumirSalas(LocalDate inicio, LocalDate fim, Usuario usuario) {
		validar(inicio, fim, usuario);

		try (Session session = HibernateUtils.getSessionFactory().openSession()) {
			List<ResumoDaSala> resumos = new ArrayList<>();
			List<Sala> salas = salaDAO.listarTodasAtivas(session);

			for (Sala sala : salas) {
				Instant de = inicio.atStartOfDay(sala.getFuso()).toInstant();
				Instant ate = fim.plusDays(1).atStartOfDay(sala.getFuso()).toInstant();

				Map<StatusReserva, Long> quantidadePorStatus = new EnumMap<>(StatusReserva.class);
				List<Object[]> contarPorStatus = reservaDAO.contarPorStatusNoPeriodo(session, sala.getId(), de, ate);
				
				for (Object[] linha : contarPorStatus) {
					quantidadePorStatus.put((StatusReserva) linha[0], (Long) linha[1]);
				}
				
				resumos.add(new ResumoDaSala(sala, quantidadePorStatus));
			}
			return resumos;
		}
	}

	private void validar(LocalDate inicio, LocalDate fim, Usuario usuario) {
		if (usuario == null || !usuario.usuarioAdministrador()) {
			throw new RegraNegocioException("Apenas administradores podem ver relatórios.");
		}
		
		if (inicio == null || fim == null) {
			throw new RegraNegocioException("Informe o período.");
		}
		
		if (fim.isBefore(inicio)) {
			throw new RegraNegocioException("A data final deve ser igual ou posterior à inicial.");
		}
	}

}
