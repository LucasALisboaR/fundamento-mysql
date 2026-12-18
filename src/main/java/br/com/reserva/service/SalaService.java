package br.com.reserva.service;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;

import org.hibernate.Session;
import org.hibernate.Transaction;

import br.com.config.HibernateUtils;
import br.com.reserva.dao.RecursoDAO;
import br.com.reserva.dao.ReservaDAO;
import br.com.reserva.dao.SalaDAO;
import br.com.reserva.model.Recurso;
import br.com.reserva.model.Sala;
import br.com.reserva.model.Usuario;

public class SalaService {
	private static final String OPERACAO_NAO_PERMITIDA = "Operação não permitida.";
	private static final String SALA_NAO_EXISTE = "A sala não existe.";

	private final SalaDAO salaDAO = new SalaDAO();
	private final ReservaDAO reservaDAO = new ReservaDAO();
	private final RecursoDAO recursoDAO = new RecursoDAO();
	private final Clock clock;

	public SalaService(Clock clock) {
		this.clock = clock;
	}

	public Sala criar(String nome, Integer capacidade, ZoneId fuso, LocalTime abertura, LocalTime fechamento,
			Set<DayOfWeek> diasFuncionamento, Set<Long> recursoIds, Usuario usuario) {

		validarUsuario(usuario);

		try (Session session = HibernateUtils.getSessionFactory().openSession()) {
			Transaction tx = session.beginTransaction();
			try {

				validar(nome, capacidade, fuso, abertura, fechamento, diasFuncionamento);

				Sala sala = new Sala(nome.trim(), capacidade, fuso, abertura, fechamento);

				aplicarDiasDeFuncionamento(sala, diasFuncionamento);

				aplicarRecursos(session, sala, recursoIds);

				session.persist(sala);

				tx.commit();
				return sala;
			} catch (RuntimeException e) {
				if (tx.isActive()) {
					tx.rollback();
				}
				throw e;
			}
		}
	}

	public List<Sala> listarTodas(boolean todas) {
		try (Session session = HibernateUtils.getSessionFactory().openSession()) {
			return todas ? salaDAO.listarTodas(session) : salaDAO.listarTodasAtivas(session);
		}
	}

	public Sala editar(String nome, Integer capacidade, ZoneId fuso, LocalTime abertura, LocalTime fechamento,
			Set<DayOfWeek> diasFuncionamento, Set<Long> recursoIds, Long salaId, Usuario usuario) {

		validarUsuario(usuario);

		try (Session session = HibernateUtils.getSessionFactory().openSession()) {
			Transaction tx = session.beginTransaction();
			try {
				Sala sala = salaDAO.buscarPorId(session, salaId);
				if (sala == null) {
					throw new RegraNegocioException(SALA_NAO_EXISTE);
				}

				Instant agora = clock.instant();
				boolean possuiReserva = reservaDAO.temReservasNaSala(session, sala.getId(), agora);
				if (possuiReserva) {
					throw new RegraNegocioException("A sala possui reservas futuras e não pode ser desativada.");
				}
				
				aplicarEdicao(nome, capacidade, fuso, abertura, fechamento, diasFuncionamento, sala);
				
				if (recursoIds != null)
					aplicarRecursos(session, sala, recursoIds);

				validar(sala.getNome(), sala.getCapacidade(), sala.getFuso(), sala.getAbertura(), sala.getFechamento(),
						sala.getDiasFuncionamento());

				tx.commit();
				return sala;
			} catch (Exception e) {
				if (tx.isActive()) {
					tx.rollback();
				}
				throw e;
			}
		}
	}

	public void ativarOuDesativar(Boolean valor, Long salaId, Usuario usuario) {
		validarUsuario(usuario);

		try (Session session = HibernateUtils.getSessionFactory().openSession()) {
			Transaction tx = session.beginTransaction();
			try {

				Sala sala = salaDAO.buscarPorId(session, salaId);
				if (sala == null) {
					throw new RegraNegocioException(SALA_NAO_EXISTE);
				}

				if (sala.getAtiva() && valor.equals(true)) {
					throw new RegraNegocioException("A sala já está ativa.");
				}

				if (!sala.getAtiva() && valor.equals(false)) {
					throw new RegraNegocioException("A sala já está inativa.");
				}

				Instant agora = clock.instant();
				boolean possuiReserva = reservaDAO.temReservasNaSala(session, sala.getId(), agora);
				if (possuiReserva && valor.equals(false)) {
					throw new RegraNegocioException("A sala possui reservas futuras e não pode ser desativada.");
				}

				sala.setAtiva(valor);

				tx.commit();
			} catch (RuntimeException e) {
				if (tx.isActive()) {
					tx.rollback();
				}
				throw e;
			}
		}
	}

	public void validar(String nome, Integer capacidade, ZoneId fuso, LocalTime abertura, LocalTime fechamento,
			Set<DayOfWeek> diasFuncionamento) {

		if (nome == null || nome.isBlank())
			throw new RegraNegocioException("O nome da sala deve ser informado.");

		if (nome.trim().length() > 120)
			throw new RegraNegocioException("O nome da sala não pode passar de 120 caracteres.");

		if (capacidade == null || capacidade < 1)
			throw new RegraNegocioException("A capacidade da sala deve ser de pelo menos 1.");

		if (fuso == null)
			throw new RegraNegocioException("O fuso da sala deve ser informado.");

		if (abertura == null)
			throw new RegraNegocioException("A hora de abertura da sala deve ser informada.");

		if (fechamento == null)
			throw new RegraNegocioException("A hora de fechamento da sala deve ser informada.");

		if (!fechamento.isAfter(abertura))
			throw new RegraNegocioException("A hora de fechamento da sala deve ser posterior que a hora de abertura.");

		if (abertura.getMinute() % 15 != 0 || abertura.getSecond() != 0 || fechamento.getMinute() % 15 != 0
				|| fechamento.getSecond() != 0)
			throw new RegraNegocioException("Os horários de abertura e fechamento devem ser múltiplos de 15 minutos.");

		if (diasFuncionamento == null || diasFuncionamento.isEmpty())
			throw new RegraNegocioException("A sala deve ter seus dias de funcionamento informados.");

	}

	private void validarUsuario(Usuario usuarioLogado) {
		if (usuarioLogado == null || !usuarioLogado.usuarioAdministrador()) {
			throw new RegraNegocioException(OPERACAO_NAO_PERMITIDA);
		}
	}

	private void aplicarRecursos(Session session, Sala sala, Set<Long> recursoIds) {
		Set<Long> ids = recursoIds != null ? recursoIds : Set.of();
		List<Recurso> recursos = recursoDAO.buscarPorIds(session, ids);
		if (recursos.size() != ids.size()) {
			throw new RegraNegocioException("Recurso não encontrado.");
		}
		sala.zeraRecursos();
		for (Recurso recurso : recursos) {
			sala.addRecurso(recurso);
		}
	}

	private void aplicarDiasDeFuncionamento(Sala sala, Set<DayOfWeek> diasFuncionamento) {
		Set<DayOfWeek> dias = diasFuncionamento != null ? diasFuncionamento : Set.of();
		sala.zeraDiasDeFuncionamento();
		for (DayOfWeek dia : dias) {
			sala.addDiaFuncionamento(dia);
		}
	}

	private void aplicarEdicao(String nome, Integer capacidade, ZoneId fuso, LocalTime abertura, LocalTime fechamento,
			Set<DayOfWeek> diasFuncionamento, Sala sala) {

		if (nome != null)
			sala.setNome(nome);

		if (capacidade != null)
			sala.setCapacidade(capacidade);

		if (fuso != null)
			sala.setFuso(fuso);

		if (abertura != null)
			sala.setAbertura(abertura);

		if (fechamento != null)
			sala.setFechamento(fechamento);

		if (diasFuncionamento != null)
			aplicarDiasDeFuncionamento(sala, diasFuncionamento);
	}
}
