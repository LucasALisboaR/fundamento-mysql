package br.com.reserva.minhasreservas;

import java.time.Clock;
import java.util.List;
import java.util.Optional;

import br.com.reserva.comum.NaoEncontradoException;
import br.com.reserva.comum.RegraNegocioException;
import br.com.reserva.comum.Transacao;
import br.com.reserva.reserva.Reserva;
import br.com.reserva.reserva.ReservaDAO;
import br.com.reserva.reserva.ReservaService;
import br.com.reserva.sala.Sala;
import br.com.reserva.sala.SalaDAO;
import br.com.reserva.serie.EscopoDaSerie;
import br.com.reserva.serie.PreviaDaSerie;
import br.com.reserva.serie.SerieService;
import br.com.reserva.usuario.Usuario;

/*
 * Tela "Minhas reservas": lista as próximas do usuário e encaminha cada ação
 * para quem tem a regra (ReservaService para avulsa, SerieService para série).
 */
public class MinhasReservasService {

	private final Clock clock;
	private final ReservaService reservaService;
	private final SerieService serieService;

	private final ReservaDAO reservaDAO = new ReservaDAO();
	private final SalaDAO salaDAO = new SalaDAO();

	public MinhasReservasService(Clock clock) {
		this.clock = clock;
		this.reservaService = new ReservaService(clock);
		this.serieService = new SerieService(clock);
	}

	/** CONFIRMADA e EM_USO que ainda não terminaram (a reunião em andamento fica: é a hora do check-in). */
	public List<Reserva> listarProximas(Usuario usuario) {
		return Transacao.ler(session -> reservaDAO.buscarProximasDoUsuario(session, usuario.getId(), clock.instant()));
	}

	/** A reserva, se for do usuário e ainda puder ser alterada. */
	public Optional<Reserva> buscarAlteravel(Usuario usuario, Long reservaId) {
		return listarProximas(usuario).stream().filter(r -> r.getId().equals(reservaId))
				.filter(r -> r.podeSerAlterada(clock.instant())).findFirst();
	}

	public ResultadoDaAlteracao alterar(AlteracaoDeReserva alteracao, Usuario usuario) {
		Reserva reserva = buscarAlteravel(usuario, alteracao.reservaId())
				.orElseThrow(() -> new RegraNegocioException("Esta reserva não pode mais ser alterada."));

		if (reserva.deSerie()) {
			EscopoDaSerie escopo = alteracao.escopo() != null ? alteracao.escopo() : EscopoDaSerie.SO_ESTA;
			PreviaDaSerie resultado = serieService.editar(reserva.getId(), escopo, alteracao.salaId(),
					alteracao.titulo(), alteracao.inicio(), alteracao.fim(), usuario);
			if (!resultado.conflitantes().isEmpty()) {
				return new ResultadoDaAlteracao.ComConflito(salaDeDestino(alteracao.salaId()),
						resultado.conflitantes());
			}
			return new ResultadoDaAlteracao.Alterada(resultado.livres().size());
		}

		Sala sala = salaDeDestino(alteracao.salaId());
		if (alteracao.dia() == null) {
			throw new RegraNegocioException("Informe o dia.");
		}
		reservaService.editar(reserva.getId(), sala.getId(), alteracao.titulo(),
				sala.instante(alteracao.dia(), alteracao.inicio()), sala.instante(alteracao.dia(), alteracao.fim()),
				usuario);
		return new ResultadoDaAlteracao.Alterada(1);
	}

	/** Sem escopo (ou SO_ESTA) cancela só a escolhida, pelas regras do ReservaService. */
	public List<Reserva> cancelar(Long reservaId, EscopoDaSerie escopo, Usuario usuario) {
		return serieService.cancelar(reservaId, escopo != null ? escopo : EscopoDaSerie.SO_ESTA, usuario);
	}

	public void fazerCheckin(Long reservaId, Usuario usuario) {
		reservaService.fazerCheckin(reservaId, usuario);
	}

	private Sala salaDeDestino(Long salaId) {
		if (salaId == null) {
			throw new RegraNegocioException("A sala é obrigatória.");
		}
		return Transacao.ler(session -> salaDAO.buscarPorId(session, salaId))
				.orElseThrow(() -> new NaoEncontradoException("A sala não existe."));
	}
}
