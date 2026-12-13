package br.com.reserva.serie;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

import org.hibernate.Session;

import br.com.reserva.comum.AcessoNegadoException;
import br.com.reserva.comum.NaoEncontradoException;
import br.com.reserva.comum.RegraNegocioException;
import br.com.reserva.comum.Transacao;
import br.com.reserva.comum.log.Eventos;
import br.com.reserva.reserva.Disponibilidade;
import br.com.reserva.reserva.Disponibilidade.Impedimento;
import br.com.reserva.reserva.RegrasDeReserva;
import br.com.reserva.reserva.Reserva;
import br.com.reserva.reserva.ReservaDAO;
import br.com.reserva.reserva.ReservaService;
import br.com.reserva.reserva.StatusReserva;
import br.com.reserva.sala.Sala;
import br.com.reserva.sala.SalaDAO;
import br.com.reserva.usuario.Usuario;

public class SerieService {
	private static final String SALA_NAO_EXISTE = "A sala não existe.";
	private static final String RESERVA_NAO_EXISTE = "A reserva não existe.";

	private final Clock clock;

	private final SalaDAO salaDAO = new SalaDAO();
	private final Disponibilidade disponibilidade = new Disponibilidade();
	private final ReservaDAO reservaDAO = new ReservaDAO();
	private final SerieReservaDAO serieReservaDao = new SerieReservaDAO();
	private final ReservaService reservaService;
	private final RegrasDeReserva regras;

	public SerieService(Clock clock) {
		this.clock = clock;
		reservaService = new ReservaService(clock);
		regras = new RegrasDeReserva(clock);
	}

	public PreviaDaSerie previa(PedidoDeSerie pedido, Usuario usuario) {
		return Transacao.ler(session -> {
			Sala sala = salaDAO.buscarPorId(session, pedido.salaId())
					.orElseThrow(() -> new NaoEncontradoException(SALA_NAO_EXISTE));

			validarSerie(sala, pedido);

			return classificar(session, sala, pedido, usuario);
		});
	}

	public PreviaDaSerie criar(PedidoDeSerie pedido, ModoDeCriacao modo, Usuario usuario) {
		record Criada(Long serieId, PreviaDaSerie resultado) {
		}
		Criada criada = Transacao.executar(session -> {
			Sala sala = salaDAO.buscaUmETravaSala(session, pedido.salaId())
					.orElseThrow(() -> new NaoEncontradoException(SALA_NAO_EXISTE));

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

			return new Criada(serieReserva.getId(), resultadoDaSerie);
		});
		Eventos.registrar("Série " + criada.serieId() + " (" + pedido.tipo() + ") criada na sala " + pedido.salaId()
				+ ": " + criada.resultado().livres().size() + " reserva(s), "
				+ criada.resultado().conflitantes().size() + " conflitante(s) não criada(s), usuário "
				+ usuario.getId() + ".");
		return criada.resultado();
	}

	public List<Reserva> cancelar(Long reservaId, EscopoDaSerie escopo, Usuario usuario) {

		if (escopo == EscopoDaSerie.SO_ESTA) {
			return List.of(reservaService.cancelar(reservaId, usuario));
		}

		List<Reserva> canceladas = Transacao.executar(session -> {
			Reserva reserva = reservaDAO.buscarPorId(session, reservaId)
					.orElseThrow(() -> new NaoEncontradoException(RESERVA_NAO_EXISTE));

			if (!reserva.podeSerGerenciadaPor(usuario)) {
				throw new AcessoNegadoException();
			}

			if (!reserva.deSerie()) {
				throw new RegraNegocioException("A reserva não faz parte de uma série.");
			}

			serieReservaDao.buscaUmETravaSerie(session, reserva.getSerie().getId());

			Instant agora = clock.instant();
			Instant aPartirDe = escopo == EscopoDaSerie.TODAS ? agora : reserva.getInicioUtc();
			List<Reserva> alvo = reservaDAO.buscarFuturasConfirmadasDaSerieETrava(session,
					reserva.getSerie().getId(), aPartirDe, agora);

			boolean escolhidaCancelavel = alvo.stream().anyMatch(c -> c.getId().equals(reservaId));
			if (!escolhidaCancelavel) {
				throw new RegraNegocioException("A reserva não pode ser cancelada.");
			}

			alvo.forEach(Reserva::cancelar);

			return alvo;
		});
		Eventos.registrar(canceladas.size() + " reserva(s) da série cancelada(s) a partir da reserva " + reservaId
				+ " (" + escopo + "), usuário " + usuario.getId() + ".");
		return canceladas;
	}

	public PreviaDaSerie editar(Long reservaId, EscopoDaSerie escopo, Long salaId, String titulo,
			LocalTime novaHoraInicio, LocalTime novaHoraFim, Usuario usuario) {
		PreviaDaSerie resultado = Transacao.executar(session -> {

			if (salaId == null) {
				throw new RegraNegocioException("A sala é obrigatória.");
			}

			Sala sala = salaDAO.buscaUmETravaSala(session, salaId)
					.orElseThrow(() -> new NaoEncontradoException(SALA_NAO_EXISTE));

			Reserva reserva = reservaDAO.buscarPorId(session, reservaId)
					.orElseThrow(() -> new NaoEncontradoException(RESERVA_NAO_EXISTE));

			if (!reserva.ehDe(usuario)) {
				throw new AcessoNegadoException();
			}

			if (!reserva.deSerie()) {
				throw new RegraNegocioException("A reserva não faz parte de uma série.");
			}

			Instant agora = clock.instant();
			Instant aPartirDe = escopo == EscopoDaSerie.TODAS ? agora : reserva.getInicioUtc();

			List<Reserva> alvo = reservaDAO.buscarFuturasConfirmadasDaSerieETrava(session,
					reserva.getSerie().getId(), aPartirDe, agora);

			if (escopo == EscopoDaSerie.SO_ESTA) {
				alvo = alvo.stream().filter(r -> r.getId().equals(reservaId)).toList();
			}

			boolean escolhida = alvo.stream().anyMatch(c -> c.getId().equals(reservaId));
			if (!escolhida) {
				throw new RegraNegocioException("A alteração só é permitida antes do início da reserva.");
			}

			boolean trocaDeSala = !reserva.getSala().getId().equals(salaId);
			if (trocaDeSala && escopo != EscopoDaSerie.TODAS) {
				throw new RegraNegocioException(
						"Para trocar de sala, a alteração deve valer para todas as reservas da série.");
			}

			List<Ocorrencia> livres = new ArrayList<>();
			List<OcorrenciaConflitante> conflitantes = new ArrayList<>();

			for (Reserva r : alvo) {
				// O dia é lido no fuso da sala ANTIGA; a hora nova é montada no fuso da sala de destino.
				ZonedDateTime inicioLocal = r.getSala().local(r.getInicioUtc());
				ZonedDateTime fimLocal = r.getSala().local(r.getFimUtc());
				LocalDate dia = inicioLocal.toLocalDate();
				LocalTime horaInicio = novaHoraInicio != null ? novaHoraInicio : inicioLocal.toLocalTime();
				LocalTime horaFim = novaHoraFim != null ? novaHoraFim : fimLocal.toLocalTime();

				// Antes dos set: senão o auto-flush da próxima query manda um UPDATE que viola o CHECK.
				if (!horaFim.isAfter(horaInicio)) {
					throw new RegraNegocioException("O horário final deve ser depois do horário inicial.");
				}

				r.setInicioUtc(sala.instante(dia, horaInicio));
				r.setFimUtc(sala.instante(dia, horaFim));
				r.setSala(sala);
				if (titulo != null && !titulo.isBlank()) {
					r.setTitulo(titulo);
				}

				Ocorrencia ocorrencia = new Ocorrencia(r.getInicioUtc(), r.getFimUtc());
				String motivo = motivoDoConflito(session, r);
				if (motivo == null) {
					livres.add(ocorrencia);
				} else {
					conflitantes.add(new OcorrenciaConflitante(ocorrencia, motivo));
				}
			}

			// Tudo ou nada: com qualquer conflito, desfaz e devolve a lista para a tela.
			if (!conflitantes.isEmpty()) {
				session.getTransaction().setRollbackOnly();
			}
			return new PreviaDaSerie(livres, conflitantes);
		});
		Eventos.registrar(resultado.conflitantes().isEmpty()
				? resultado.livres().size() + " reserva(s) da série alterada(s) a partir da reserva " + reservaId
						+ " (" + escopo + ")."
				: "Alteração da série da reserva " + reservaId + " desfeita: " + resultado.conflitantes().size()
						+ " ocorrência(s) em conflito.");
		return resultado;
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

	/** Motivo pelo qual a ocorrência não pode ser criada, ou null se está livre. */
	private String motivoDoConflito(Session session, Reserva reserva) {
		try {
			regras.validar(reserva);
		} catch (RegraNegocioException e) {
			return e.getMessage();
		}
		return disponibilidade.impedimento(session, reserva)
				.map(i -> i == Impedimento.BLOQUEIO ? "Sala bloqueada neste horário." : "Já existe reserva neste horário.")
				.orElse(null);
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

		LocalDate limiteMaximoFuturo = sala.hoje(clock).plusDays(60);
		if (pedido.dataFim().isAfter(limiteMaximoFuturo)) {
			throw new RegraNegocioException("Antecedência máxima de 60 dias para recorrência.");
		}
	}

}
