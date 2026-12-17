package br.com.reserva.service;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

import org.hibernate.Session;
import org.hibernate.Transaction;

import br.com.config.HibernateUtils;
import br.com.reserva.dao.BloqueioDAO;
import br.com.reserva.dao.ReservaDAO;
import br.com.reserva.dao.SalaDAO;
import br.com.reserva.model.Perfil;
import br.com.reserva.model.Reserva;
import br.com.reserva.model.Sala;
import br.com.reserva.model.StatusReserva;
import br.com.reserva.model.Usuario;

public class ReservaService {
	private static final Duration ANTECEDENCIA_MAXIMA_DURATION = Duration.ofDays(60);
	private static final Duration DURACAO_MINIMA = Duration.ofMinutes(15);
	private static final Duration DURACAO_MAXIMA = Duration.ofHours(4);
	public static final Duration LIMITE_CHECKIN = Duration.ofMinutes(16);
	private static final String RESERVA_NAO_EXISTE = "A reserva não existe.";

	private final Clock clock;

	private final SalaDAO sDAO = new SalaDAO();
	private final ReservaDAO rDAO = new ReservaDAO();
	private final BloqueioDAO bloqueioDAO = new BloqueioDAO();

	public ReservaService(Clock clock) {
		this.clock = clock;
	}

	public void validar(Reserva reserva) {
		Sala sala = reserva.getSala();
		Instant inicio = reserva.getInicioUtc();
		Instant fim = reserva.getFimUtc();
		ZoneId fusoSala = sala.getFuso();

		if (!fim.isAfter(inicio)) {
			throw new RegraNegocioException("O fim da reserva deve ser depois do inicio.");
		}

		if (!emMultiploDe15(inicio, fusoSala) || !emMultiploDe15(fim, fusoSala)) {
			throw new RegraNegocioException("Os horários devem ser múltiplos de 15 minutos (ex.: 00, 15, 30, 45).");
		}

		Duration duracao = Duration.between(inicio, fim);
		if (duracao.compareTo(DURACAO_MINIMA) < 0 || duracao.compareTo(DURACAO_MAXIMA) > 0) {
			throw new RegraNegocioException("A duração deve ser de no mínimo 15 minutos e no máximo 4 horas.");
		}

		Instant agora = clock.instant();
		if (inicio.isBefore(agora)) {
			throw new RegraNegocioException("Não é possível fazer reservas no passado.");
		}

		Instant limiteMaximo = agora.plus(ANTECEDENCIA_MAXIMA_DURATION);
		if (inicio.isAfter(limiteMaximo)) {
			throw new RegraNegocioException("A antecedência máxima para reserva é de 60 dias.");
		}

		ZonedDateTime inicioLocal = inicio.atZone(fusoSala);
		ZonedDateTime fimLocal = fim.atZone(fusoSala);
		DayOfWeek diaDasemana = inicioLocal.getDayOfWeek();
		if (!sala.getDiasFuncionamento().contains(diaDasemana)) {
			throw new RegraNegocioException("A sala não funciona neste dia da semana.");
		}

		if (!inicioLocal.toLocalDate().equals(fimLocal.toLocalDate())) {
			throw new RegraNegocioException("A reserva deve iniciar e terminar no mesmo dia.");
		}

		LocalTime horaDeInicioLocal = inicioLocal.toLocalTime();
		LocalTime horaDeFimLocal = fimLocal.toLocalTime();
		if (horaDeInicioLocal.isBefore(sala.getAbertura()) || horaDeFimLocal.isAfter(sala.getFechamento())) {
			throw new RegraNegocioException("Horário fora do funcionamento da sala (" + sala.getAbertura() + " às "
					+ sala.getFechamento() + ").");
		}

		Integer participantes = reserva.getParticipantes();
		boolean temParticipante = participantes != null && participantes > 0;
		if (!temParticipante) {
			throw new RegraNegocioException("A reserva deve possuir pelo menos 1 participante.");
		}

		if (participantes > sala.getCapacidade()) {
			throw new RegraNegocioException("O número de participantes excede a capacidade da sala.");
		}
	}

	public void reservar(Reserva reserva) {
		validar(reserva);

		usuarioAugustoNaoReserva(reserva.getUsuario());

		try (Session session = HibernateUtils.getSessionFactory().openSession()) {
			Transaction tx = session.beginTransaction();
			try {

				Long salaId = reserva.getSala().getId();
				Sala sala = sDAO.buscaUmETravaSala(session, salaId);
				if (sala == null) {
					throw new RegraNegocioException("A sala não existe.");
				}

				boolean salaBloqueada = bloqueioDAO.existeBloqueio(session, salaId, reserva.getInicioUtc(),
						reserva.getFimUtc());
				if (salaBloqueada) {
					throw new RegraNegocioException("Existe um bloqueio na sala selecionada.");
				}

				if (rDAO.existeConflito(session, reserva)) {
					throw new RegraNegocioException("Não foi possível reservar, houve um conflito.");
				}

				session.persist(reserva);

				tx.commit();
			} catch (RuntimeException e) {
				tx.rollback();
				throw e;
			}
		}
	}

	public void usuarioAugustoNaoReserva(Usuario usuario) {
		if (usuario.getId().equals(3L) && (usuario.getBloqueio().equals(null) || usuario.getBloqueio())) {
			throw new RegraNegocioException("O usuário Augusto não pode criar reserva");
		}
	}

	public Reserva cancelar(Long reservaId, Usuario usuario) {
		try (Session session = HibernateUtils.getSessionFactory().openSession()) {
			Transaction tx = session.beginTransaction();
			try {

				Reserva reserva = rDAO.buscaUmETravaReserva(session, reservaId);
				if (reserva == null) {
					throw new RegraNegocioException(RESERVA_NAO_EXISTE);
				}

				boolean usuarioAdm = usuario.getPerfil().equals(Perfil.ADMINISTRADOR);
				boolean donoDaReserva = reserva.getUsuario().getId().equals(usuario.getId());
				if (!donoDaReserva && !usuarioAdm) {
					throw new RegraNegocioException("Esta operação não é permitida.");
				}

				Instant agora = clock.instant();
				Instant inicio = reserva.getInicioUtc();
				if (!inicio.isAfter(agora)) {
					throw new RegraNegocioException("Essa reserva não pode ser cancelada após o início.");
				}

				if (!reserva.getStatus().podeIrPara(StatusReserva.CANCELADA)) {
					throw new RegraNegocioException("A reserva não pode ser cancelada.");
				}

				reserva.setStatus(StatusReserva.CANCELADA);

				tx.commit();
				return reserva;
			} catch (RuntimeException e) {
				tx.rollback();
				throw e;
			}
		}
	}

	public void fazerCheckin(Long reservaId, Usuario usuario) {
		try (Session session = HibernateUtils.getSessionFactory().openSession()) {
			Transaction tx = session.beginTransaction();
			try {

				Reserva reserva = rDAO.buscaUmETravaReserva(session, reservaId);
				if (reserva == null) {
					throw new RegraNegocioException(RESERVA_NAO_EXISTE);
				}

				boolean donoDaReserva = reserva.getUsuario().getId().equals(usuario.getId());
				if (!donoDaReserva) {
					throw new RegraNegocioException("Esta operação não é permitida.");
				}

				Instant agora = clock.instant();
				Instant inicio = reserva.getInicioUtc();
				Instant limite = inicio.plus(LIMITE_CHECKIN);
				boolean dentroDaJanela = !agora.isBefore(inicio) && agora.isBefore(limite);
				if (!dentroDaJanela) {
					throw new RegraNegocioException("O check-in só é permitido do início até 15 minutos depois.");
				}

				if (!reserva.getStatus().podeIrPara(StatusReserva.EM_USO)) {
					throw new RegraNegocioException("A reserva não pode ser considerada em uso.");
				}

				reserva.setStatus(StatusReserva.EM_USO);
				reserva.setCheckinEm(agora);

				tx.commit();
			} catch (RuntimeException e) {
				tx.rollback();
				throw e;
			}
		}
	}

	public void editar(Long reservaId, Long salaId, String titulo, Instant novoInicio, Instant novoFim,
			Usuario usuario) {
		try (Session session = HibernateUtils.getSessionFactory().openSession()) {
			Transaction tx = session.beginTransaction();
			try {

				if (salaId == null) {
					throw new RegraNegocioException("A sala é obrigatório.");
				}

				Sala sala = sDAO.buscaUmETravaSala(session, salaId);
				if (sala == null) {
					throw new RegraNegocioException("A sala não existe.");
				}

				Reserva reserva = rDAO.buscaUmETravaReserva(session, reservaId);
				if (reserva == null) {
					throw new RegraNegocioException(RESERVA_NAO_EXISTE);
				}

				boolean donoDaReserva = reserva.getUsuario().getId().equals(usuario.getId());
				if (!donoDaReserva) {
					throw new RegraNegocioException("Esta operação não é permitida.");
				}

				boolean trocaDeSala = !reserva.getSala().getId().equals(salaId);
				if (reserva.getSerie() != null && trocaDeSala) {
					throw new RegraNegocioException(
							"Para trocar de sala, a alteração deve valer para todas as reservas da série.");
				}

				boolean reservaConfirmada = reserva.getStatus().equals(StatusReserva.CONFIRMADA);
				Instant agora = clock.instant();
				Instant inicio = reserva.getInicioUtc();
				boolean aindaNaoComecou = inicio.isAfter(agora);
				if (!reservaConfirmada || !aindaNaoComecou) {
					throw new RegraNegocioException("A alteração só é permitida antes do início da reserva.");
				}

				reserva.setSala(sala);

				if (titulo != null && !titulo.isBlank()) {
					reserva.setTitulo(titulo);
				}

				if (novoInicio != null) {
					reserva.setInicioUtc(novoInicio);
				}

				if (novoFim != null) {
					reserva.setFimUtc(novoFim);
				}

				validar(reserva);

				if (bloqueioDAO.existeBloqueio(session, sala.getId(), reserva.getInicioUtc(), reserva.getFimUtc())) {
					throw new RegraNegocioException("Existe um bloqueio na sala selecionada.");
				}

				if (rDAO.existeConflito(session, reserva)) {
					throw new RegraNegocioException("Não foi possível reservar, houve um conflito.");
				}
				tx.commit();
			} catch (RuntimeException e) {
				tx.rollback();
				throw e;
			}
		}
	}

	public int processarCicloDeVida() {
		try (Session session = HibernateUtils.getSessionFactory().openSession()) {
			Transaction tx = session.beginTransaction();
			try {
				Instant agora = clock.instant();
				int total = rDAO.marcarNaoCompareceu(session, agora.minus(LIMITE_CHECKIN))
						+ rDAO.marcarConcluidas(session, agora);
				tx.commit();
				return total;
			} catch (RuntimeException e) {
				tx.rollback();
				throw e;
			}
		}
	}


	private boolean emMultiploDe15(Instant instante, ZoneId fusoSala) {
		ZonedDateTime zdt = instante.atZone(fusoSala);
		return zdt.getMinute() % 15 == 0 && zdt.getSecond() == 0 && zdt.getNano() == 0;
	}
}
