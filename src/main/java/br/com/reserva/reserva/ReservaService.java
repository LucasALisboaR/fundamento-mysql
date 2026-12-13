package br.com.reserva.reserva;

import java.time.Clock;
import java.time.Instant;

import org.hibernate.Session;

import br.com.reserva.comum.AcessoNegadoException;
import br.com.reserva.comum.NaoEncontradoException;
import br.com.reserva.comum.RegraNegocioException;
import br.com.reserva.comum.Transacao;
import br.com.reserva.comum.log.Eventos;
import br.com.reserva.reserva.Disponibilidade.Impedimento;
import br.com.reserva.sala.Sala;
import br.com.reserva.sala.SalaDAO;
import br.com.reserva.usuario.Usuario;

/*
 * Casos de uso de uma reserva avulsa: reservar, cancelar, check-in, editar e
 * o job do ciclo de vida (RN09).
 *
 * Ordem fixa das checagens: existe → permissão → horário → transição.
 * Locks: criar/editar travam a SALA de destino; mudar status trava a RESERVA.
 */
public class ReservaService {
	private static final String RESERVA_NAO_EXISTE = "A reserva não existe.";
	private static final String SALA_NAO_EXISTE = "A sala não existe.";

	private final Clock clock;
	private final RegrasDeReserva regras;

	private final SalaDAO salaDAO = new SalaDAO();
	private final ReservaDAO reservaDAO = new ReservaDAO();
	private final Disponibilidade disponibilidade = new Disponibilidade();

	public ReservaService(Clock clock) {
		this.clock = clock;
		this.regras = new RegrasDeReserva(clock);
	}

	/** Monta a reserva no fuso da sala e reserva. Devolve a reserva gravada. */
	public Reserva reservar(PedidoDeReserva pedido, Usuario usuario) {
		if (pedido.titulo() == null || pedido.titulo().isBlank()) {
			throw new RegraNegocioException("Informe o título da reserva.");
		}
		Sala sala = Transacao.ler(session -> salaDAO.buscarPorId(session, pedido.salaId()))
				.orElseThrow(() -> new NaoEncontradoException(SALA_NAO_EXISTE));

		Reserva reserva = new Reserva(pedido.titulo().trim(), sala.instante(pedido.dia(), pedido.inicio()),
				sala.instante(pedido.dia(), pedido.fim()), pedido.participantes(), StatusReserva.CONFIRMADA, null,
				sala, usuario, null);
		reservar(reserva);
		return reserva;
	}

	public void reservar(Reserva reserva) {
		regras.validar(reserva);
		Transacao.executarSemRetorno(session -> {
			salaDAO.buscaUmETravaSala(session, reserva.getSala().getId())
					.orElseThrow(() -> new NaoEncontradoException(SALA_NAO_EXISTE));

			exigirDisponivel(session, reserva);

			session.persist(reserva);
		});
		Eventos.registrar("Reserva " + reserva.getId() + " criada na sala " + reserva.getSala().getId() + ": "
				+ reserva.getInicioUtc() + " a " + reserva.getFimUtc() + ", " + reserva.getParticipantes()
				+ " participante(s), usuário " + reserva.getUsuario().getId() + ".");
	}

	public Reserva cancelar(Long reservaId, Usuario usuario) {
		Reserva cancelada = Transacao.executar(session -> {
			Reserva reserva = travarReserva(session, reservaId);

			if (!reserva.podeSerGerenciadaPor(usuario)) {
				throw new AcessoNegadoException();
			}

			if (reserva.jaComecou(clock.instant())) {
				throw new RegraNegocioException("Essa reserva não pode ser cancelada após o início.");
			}

			reserva.cancelar();
			return reserva;
		});
		Eventos.registrar("Reserva " + reservaId + " cancelada pelo usuário " + usuario.getId() + ".");
		return cancelada;
	}

	public void fazerCheckin(Long reservaId, Usuario usuario) {
		Transacao.executarSemRetorno(session -> {
			Reserva reserva = travarReserva(session, reservaId);

			if (!reserva.ehDe(usuario)) {
				throw new AcessoNegadoException();
			}

			Instant agora = clock.instant();
			if (!reserva.dentroDaJanelaDeCheckin(agora)) {
				throw new RegraNegocioException("O check-in só é permitido do início até 15 minutos depois.");
			}

			reserva.registrarCheckin(agora);
		});
		Eventos.registrar("Check-in na reserva " + reservaId + ".");
	}

	/** Campos null (ou título em branco) não mudam. A sala vem sempre do formulário. */
	public void editar(Long reservaId, Long salaId, String titulo, Instant novoInicio, Instant novoFim,
			Usuario usuario) {
		Reserva alterada = Transacao.executar(session -> {
			if (salaId == null) {
				throw new RegraNegocioException("A sala é obrigatório.");
			}

			Sala sala = salaDAO.buscaUmETravaSala(session, salaId)
					.orElseThrow(() -> new NaoEncontradoException(SALA_NAO_EXISTE));

			Reserva reserva = travarReserva(session, reservaId);

			if (!reserva.ehDe(usuario)) {
				throw new AcessoNegadoException();
			}

			boolean trocaDeSala = !reserva.getSala().getId().equals(salaId);
			if (reserva.deSerie() && trocaDeSala) {
				throw new RegraNegocioException(
						"Para trocar de sala, a alteração deve valer para todas as reservas da série.");
			}

			if (!reserva.podeSerAlterada(clock.instant())) {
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

			// Sempre com o intervalo RESULTANTE (os parâmetros podem ser null).
			regras.validar(reserva);
			exigirDisponivel(session, reserva);
			return reserva;
		});
		Eventos.registrar("Reserva " + reservaId + " alterada: sala " + salaId + ", " + alterada.getInicioUtc() + " a "
				+ alterada.getFimUtc() + ".");
	}

	/** Job da RN09: UPDATEs condicionais e idempotentes. Devolve quantas reservas mudaram. */
	public int processarCicloDeVida() {
		return Transacao.executar(session -> {
			Instant agora = clock.instant();
			return reservaDAO.marcarNaoCompareceu(session, agora.minus(Reserva.LIMITE_CHECKIN))
					+ reservaDAO.marcarConcluidas(session, agora);
		});
	}

	private Reserva travarReserva(Session session, Long reservaId) {
		return reservaDAO.buscaUmETravaReserva(session, reservaId)
				.orElseThrow(() -> new NaoEncontradoException(RESERVA_NAO_EXISTE));
	}

	private void exigirDisponivel(Session session, Reserva reserva) {
		disponibilidade.impedimento(session, reserva).ifPresent(impedimento -> {
			throw new RegraNegocioException(impedimento == Impedimento.BLOQUEIO
					? "Existe um bloqueio na sala selecionada."
					: "Não foi possível reservar, houve um conflito.");
		});
	}
}
