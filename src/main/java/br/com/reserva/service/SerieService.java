package br.com.reserva.service;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.hibernate.Session;
import org.hibernate.Transaction;

import br.com.config.HibernateUtils;
import br.com.reserva.dao.BloqueioDAO;
import br.com.reserva.dao.ReservaDAO;
import br.com.reserva.dao.SalaDAO;
import br.com.reserva.model.Reserva;
import br.com.reserva.model.Sala;
import br.com.reserva.model.SerieReserva;
import br.com.reserva.model.StatusReserva;
import br.com.reserva.model.TipoRecorrencia;
import br.com.reserva.model.Usuario;

public class SerieService {
	private final Clock clock;

	private final SalaDAO salaDAO = new SalaDAO();
	private final BloqueioDAO bloqueioDAO = new BloqueioDAO();
	private final ReservaDAO reservaDAO = new ReservaDAO();
	private final ReservaService reservaService;

	public SerieService(Clock clock) {
		this.clock = clock;
		reservaService = new ReservaService(clock);
	}

	public PreviaDaSerie previa(PedidoDeSerie pedido, Usuario usuario) {

		try (Session session = openSession()) {
			Sala sala = salaDAO.buscarPorId(session, pedido.salaId());
			if (sala == null) {
				throw new RegraNegocioException("A sala não existe.");
			}

			validarSerie(sala, pedido);

			return classificar(session, sala, pedido, usuario);
		}
	}

	public PreviaDaSerie criar(PedidoDeSerie pedido, ModoDeCriacao modo, Usuario usuario) {
		try (Session session = openSession()) {
			Transaction tx = session.beginTransaction();
			try {
				Sala sala = salaDAO.buscaUmETravaSala(session, pedido.salaId());
				if (sala == null) {
					throw new RegraNegocioException("A sala não existe.");
				}

				validarSerie(sala, pedido);

				PreviaDaSerie resultadoDaSerie = classificar(session, sala, pedido, usuario);
				
				if (modo != ModoDeCriacao.SO_LIVRES && !resultadoDaSerie.conflitantes().isEmpty()) {
					throw new RegraNegocioException("Há ocorrências em conflito; nenhuma reserva foi criada.");
				}

				if (modo == ModoDeCriacao.SO_LIVRES && resultadoDaSerie.livres().isEmpty()) {
					throw new RegraNegocioException("Nenhuma ocorrência livre para criar.");
				}

				SerieReserva serieReserva = new SerieReserva(pedido.tipo(), pedido.dataFim(), usuario);
				if (pedido.diasSemana() != null) {
					for (DayOfWeek dia : pedido.diasSemana()) {
						serieReserva.addDiaSemana(dia);
					}
				}
				session.persist(serieReserva);

				for (Ocorrencia ocorrencia : resultadoDaSerie.livres()) {
					Reserva reserva = new Reserva(pedido.titulo(), ocorrencia.inicio(), ocorrencia.fim(),
							pedido.participantes(), StatusReserva.CONFIRMADA, null, sala, usuario, serieReserva);
					session.persist(reserva);
				}

				tx.commit();
				return resultadoDaSerie;
			} catch (RuntimeException e) {
				if (tx.isActive()) {
					tx.rollback();
				}
				throw e;
			}
		}
	}

	private PreviaDaSerie classificar(Session session, Sala sala, PedidoDeSerie pedido, Usuario usuario) {
		List<Ocorrencia> ocorrencias = GeradorDeOcorrencias.gerar(sala, pedido.dataInicio(), pedido.dataFim(),
				pedido.horaInicio(), pedido.horaFim(), pedido.tipo(), pedido.diasSemana());

		if (ocorrencias.isEmpty()) {
			throw new RegraNegocioException("Nenhuma ocorrência no período.");
		}

		List<Ocorrencia> livres = new ArrayList<>();
		List<OcorrenciaConflitante> conflitantes = new ArrayList<>();

		for (Ocorrencia ocorrencia : ocorrencias) {
			Reserva reserva = new Reserva(pedido.titulo(), ocorrencia.inicio(), ocorrencia.fim(),
					pedido.participantes(), StatusReserva.CONFIRMADA, null, sala, usuario, null);

			String motivo = motivoDoConflito(session, reserva);
			if (motivo == null) {
				livres.add(ocorrencia);
			} else {
				conflitantes.add(new OcorrenciaConflitante(ocorrencia, motivo));
			}
		}
		return new PreviaDaSerie(livres, conflitantes);
	}

	private String motivoDoConflito(Session session, Reserva reserva) {
		try {
			reservaService.validar(reserva);
		} catch (RegraNegocioException e) {
			return e.getMessage();
		}

		if (bloqueioDAO.existeBloqueio(session, reserva.getSala().getId(), reserva.getInicioUtc(),
				reserva.getFimUtc())) {
			return "Sala bloqueada neste horário.";
		}

		if (reservaDAO.existeConflito(session, reserva)) {
			return "Já existe reserva neste horário.";
		}
		return null;
	}

	private void validarSerie(Sala sala, PedidoDeSerie pedido) {
		if (pedido.dataFim().isBefore(pedido.dataInicio())) {
			throw new RegraNegocioException("A data final da série não pode ser antes da data inicial.");
		}

		if (pedido.tipo() == TipoRecorrencia.SEMANAL
				&& (pedido.diasSemana() == null || pedido.diasSemana().isEmpty())) {
			throw new RegraNegocioException(
					"Para uma recorrência semanal, é necessario informar o(s) dia(s) da recorrência.");
		}

		LocalDate limiteMaximoFuturo = LocalDate.now(clock.withZone(sala.getFuso())).plusDays(60);
		if (pedido.dataFim().isAfter(limiteMaximoFuturo)) {
			throw new RegraNegocioException("Antecedência máxima de 60 dias para recorrência.");
		}
	}

	private Session openSession() {
		Session session = HibernateUtils.getSessionFactory().openSession();
		return session;
	}

}
