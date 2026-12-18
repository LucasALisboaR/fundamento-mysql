package br.com.reserva.service;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

import org.hibernate.Session;
import org.hibernate.Transaction;

import br.com.config.HibernateUtils;
import br.com.reserva.dao.BloqueioDAO;
import br.com.reserva.dao.ReservaDAO;
import br.com.reserva.dao.SalaDAO;
import br.com.reserva.dao.SerieReservaDAO;
import br.com.reserva.model.Reserva;
import br.com.reserva.model.Sala;
import br.com.reserva.model.SerieReserva;
import br.com.reserva.model.StatusReserva;
import br.com.reserva.model.TipoRecorrencia;
import br.com.reserva.model.Usuario;
import br.com.reserva.service.dto.EscopoDaSerie;
import br.com.reserva.service.dto.ModoDeCriacao;
import br.com.reserva.service.dto.Ocorrencia;
import br.com.reserva.service.dto.OcorrenciaConflitante;
import br.com.reserva.service.dto.PedidoDeSerie;
import br.com.reserva.service.dto.PreviaDaSerie;

public class SerieService {
	private final Clock clock;

	private final SalaDAO salaDAO = new SalaDAO();
	private final BloqueioDAO bloqueioDAO = new BloqueioDAO();
	private final ReservaDAO reservaDAO = new ReservaDAO();
	private final SerieReservaDAO serieReservaDao = new SerieReservaDAO();
	private final ReservaService reservaService;

	public SerieService(Clock clock) {
		this.clock = clock;
		reservaService = new ReservaService(clock);
	}

	public PreviaDaSerie criar(PedidoDeSerie pedido, ModoDeCriacao modo, Usuario usuario) {
		try (Session session = HibernateUtils.getSessionFactory().openSession()) {
			Transaction tx = session.beginTransaction();
			try {
				Sala sala = salaDAO.buscaUmETravaSala(session, pedido.salaId());
				if (sala == null) {
					throw new RegraNegocioException("A sala não existe.");
				}

				validarSerie(sala, pedido);

				//retorna as reservas que conflitaram e que estão livres para criar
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

	public List<Reserva> cancelar(Long reservaId, EscopoDaSerie escopo, Usuario usuario) {

		if (escopo == EscopoDaSerie.SO_ESTA) {
			return List.of(reservaService.cancelar(reservaId, usuario));
		}

		try (Session session = HibernateUtils.getSessionFactory().openSession()) {
			Transaction tx = session.beginTransaction();
			try {
				Reserva reserva = reservaDAO.buscarPorId(session, reservaId);
				if (reserva == null) {
					throw new RegraNegocioException("A reserva não existe.");
				}

				boolean donoDaReserva = reserva.getUsuario().getId().equals(usuario.getId());
				if (!usuario.usuarioAdministrador() && !donoDaReserva) {
					throw new RegraNegocioException("Esta operação não é permitida.");
				}

				if (reserva.getSerie() == null) {
					throw new RegraNegocioException("A reserva não faz parte de uma série.");
				}

				serieReservaDao.buscaUmETravaSerie(session, reserva.getSerie().getId());

				Instant agora = clock.instant();
				Instant aPartirDe = escopo == EscopoDaSerie.TODAS ? agora : reserva.getInicioUtc();
				List<Reserva> canceladas = reservaDAO.buscarFuturasConfirmadasDaSerieETrava(session,
						reserva.getSerie().getId(), aPartirDe, agora);

				boolean escolhidaCancelavel = canceladas.stream().anyMatch(c -> c.getId().equals(reservaId));
				if (!escolhidaCancelavel) {
					throw new RegraNegocioException("A reserva não pode ser cancelada.");
				}

				for (Reserva cancelada : canceladas) {
					if (!cancelada.getStatus().podeIrPara(StatusReserva.CANCELADA)) {
						throw new RegraNegocioException("A reserva não pode ser cancelada.");
					}
					cancelada.setStatus(StatusReserva.CANCELADA);
				}

				tx.commit();
				return canceladas;
			} catch (RuntimeException e) {
				if (tx.isActive()) {
					tx.rollback();
				}
				throw e;
			}
		}
	}

	public PreviaDaSerie editar(Long reservaId, EscopoDaSerie escopo, Long salaId, String titulo,
			LocalTime novaHoraInicio, LocalTime novaHoraFim, Usuario usuario) {
		try (Session session = HibernateUtils.getSessionFactory().openSession()) {
			Transaction tx = session.beginTransaction();
			try {

				Sala sala = salaDAO.buscaUmETravaSala(session, salaId);
				if (sala == null) {
					throw new RegraNegocioException("A sala não existe.");
				}

				Reserva reserva = reservaDAO.buscarPorId(session, reservaId);
				if (reserva == null) {
					throw new RegraNegocioException("A reserva não existe.");
				}

				boolean donoDaReserva = reserva.getUsuario().getId().equals(usuario.getId());
				if (!donoDaReserva) {
					throw new RegraNegocioException("Esta operação não é permitida.");
				}

				if (reserva.getSerie() == null) {
					throw new RegraNegocioException("A reserva não faz parte de uma série.");
				}

				Instant agora = clock.instant();
				Instant aPartirDe = escopo == EscopoDaSerie.TODAS ? agora : reserva.getInicioUtc();
				List<Reserva> reservasConfirmadas = reservaDAO.buscarFuturasConfirmadasDaSerieETrava(session,
						reserva.getSerie().getId(), aPartirDe, agora);

				if (escopo == EscopoDaSerie.SO_ESTA) {
					reservasConfirmadas = reservasConfirmadas.stream().filter(r -> r.getId().equals(reservaId)).toList();
				}

				boolean escolhida = reservasConfirmadas.stream().anyMatch(c -> c.getId().equals(reservaId));
				if (!escolhida) {
					throw new RegraNegocioException("A reserva não foi encontrada");
				}
				
				boolean trocaDeSala = !reserva.getSala().getId().equals(salaId);
				if (trocaDeSala && escopo != EscopoDaSerie.TODAS) {
					throw new RegraNegocioException(
							"Para trocar de sala, a alteração deve valer para todas as reservas da série.");
				}

				List<Ocorrencia> livres = new ArrayList<>();
				List<OcorrenciaConflitante> conflitantes = new ArrayList<>();

				for (Reserva reservaConfirmada : reservasConfirmadas) {
					ZonedDateTime inicioLocal = reservaConfirmada.getInicioUtc().atZone(reservaConfirmada.getSala().getFuso());
					ZonedDateTime fimLocal = reservaConfirmada.getFimUtc().atZone(reservaConfirmada.getSala().getFuso());
					LocalDate dia = inicioLocal.toLocalDate();
					LocalTime horaInicio = novaHoraInicio != null ? novaHoraInicio : inicioLocal.toLocalTime();
					LocalTime horaFim = novaHoraFim != null ? novaHoraFim : fimLocal.toLocalTime();

					if (!horaFim.isAfter(horaInicio)) {
						throw new RegraNegocioException("O horário final deve ser depois do horário inicial.");
					}
					
					reservaConfirmada.setInicioUtc(dia.atTime(horaInicio).atZone(sala.getFuso()).toInstant());
					reservaConfirmada.setFimUtc(dia.atTime(horaFim).atZone(sala.getFuso()).toInstant());
					reservaConfirmada.setSala(sala);
					
					if (titulo != null && !titulo.isBlank()) {
						reservaConfirmada.setTitulo(titulo);
					}

					Ocorrencia ocorrencia = new Ocorrencia(reservaConfirmada.getInicioUtc(), reservaConfirmada.getFimUtc());
					String motivo = motivoDoConflito(session, reservaConfirmada);
					if (motivo == null) {
						livres.add(ocorrencia);
					} else {
						conflitantes.add(new OcorrenciaConflitante(ocorrencia, motivo));
					}
				}

				PreviaDaSerie resultado = new PreviaDaSerie(livres, conflitantes);
				
				if (!conflitantes.isEmpty()) {
					tx.rollback();
					return resultado;
				}
				tx.commit();
				return resultado;
			} catch (RuntimeException e) {
				if (tx.isActive()) {
					tx.rollback();
				}
				throw e;
			}
		}
	}
	
	public PreviaDaSerie previa(PedidoDeSerie pedido, Usuario usuario) {

		try (Session session = HibernateUtils.getSessionFactory().openSession()) {
			Sala sala = salaDAO.buscarPorId(session, pedido.salaId());
			if (sala == null) {
				throw new RegraNegocioException("A sala não existe.");
			}

			validarSerie(sala, pedido);

			return classificar(session, sala, pedido, usuario);
		}
	}

	private PreviaDaSerie classificar(Session session, Sala sala, PedidoDeSerie pedido, Usuario usuario) {
		// gera as ocorrencias da serie de acordo com o tipo
		List<Ocorrencia> ocorrencias = GeradorDeOcorrencias.gerar(sala, pedido.dataInicio(), pedido.dataFim(),
				pedido.horaInicio(), pedido.horaFim(), pedido.tipo(), pedido.diasSemana());

		if (ocorrencias.isEmpty()) {
			throw new RegraNegocioException("Nenhuma ocorrência no período.");
		}

		List<Ocorrencia> livres = new ArrayList<>();
		List<OcorrenciaConflitante> conflitantes = new ArrayList<>();

		//verifica se as ocorrencias chocam com alguma reserva existente ou com bloqueio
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

		if (pedido.tipo().equals(TipoRecorrencia.SEMANAL)
				&& (pedido.diasSemana() == null || pedido.diasSemana().isEmpty())) {
			throw new RegraNegocioException(
					"Para uma recorrência semanal, é necessario informar o(s) dia(s) da recorrência.");
		}

		LocalDate limiteMaximoFuturo = LocalDate.now(clock.withZone(sala.getFuso())).plusDays(60);
		if (pedido.dataFim().isAfter(limiteMaximoFuturo)) {
			throw new RegraNegocioException("Antecedência máxima de 60 dias para recorrência.");
		}
	}
}
