package br.com.reserva.usuario;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import br.com.reserva.comum.Transacao;
import br.com.reserva.comum.excecoes.AcessoNegadoException;
import br.com.reserva.comum.excecoes.NaoEncontradoException;
import br.com.reserva.comum.excecoes.RegraNegocioException;
import br.com.reserva.comum.log.Eventos;
import br.com.reserva.reserva.Reserva;
import br.com.reserva.reserva.ReservaDAO;
import br.com.reserva.usuario.enums.Perfil;

public class UsuarioService {

	private static final String NAO_ENCONTRADO = "Usuário não encontrado.";

	private final UsuarioDAO usuarioDAO = new UsuarioDAO();
	private final ReservaDAO reservaDao = new ReservaDAO();
	private final Clock clock;

	public UsuarioService(Clock clock) {
		this.clock = clock;
	}

	public Usuario criar(String nome, Perfil perfil, Long idUsuarioLogado) {

		Usuario criado = Transacao.executar(session -> {
			Usuario usuarioLogado = usuarioDAO.buscarPorId(session, idUsuarioLogado)
					.orElseThrow(() -> new NaoEncontradoException(NAO_ENCONTRADO));

			if (!usuarioLogado.ehAdministrador()) {
				throw new AcessoNegadoException();
			}

			validaNome(nome);

			validaPerfil(perfil);

			Usuario usuario = new Usuario(nome.trim(), perfil);
			session.persist(usuario);

			return usuario;
		});
		Eventos.registrar("Usuário " + criado.getId() + " (\"" + criado.getNome() + ", perfil: " + criado.getPerfil()
				+ "\") criado.");
		return criado;
	}

	public List<Usuario> listarTodos() {
		return Transacao.ler(usuarioDAO::listarTodosAtivos);
	}

	public Optional<Usuario> buscar(Long id) {
		return Transacao.ler(session -> usuarioDAO.buscarPorId(session, id));
	}

	public Usuario editarNome(String nome, Long usuarioLogadoId) {

		Usuario editado = Transacao.executar(session -> {
			Usuario usuario = usuarioDAO.buscarPorId(session, usuarioLogadoId)
					.orElseThrow(() -> new NaoEncontradoException(NAO_ENCONTRADO));

			validaNome(nome);

			usuario.setNome(nome.trim());
			return usuario;
		});
		Eventos.registrar("Usuário " + editado.getId() + " (\"" + editado.getNome() + "\") editado.");
		return editado;
	}

	public Usuario editarPerfil(Perfil perfil, Long usuarioParaEditarId, Long usuarioLogadoId) {

		Usuario editado = Transacao.executar(session -> {
			Usuario usuarioLogado = usuarioDAO.buscarPorId(session, usuarioLogadoId)
					.orElseThrow(() -> new NaoEncontradoException(NAO_ENCONTRADO));

			if (!usuarioLogado.ehAdministrador()) {
				throw new AcessoNegadoException();
			}

			Usuario usuarioEditado = usuarioDAO.buscarPorId(session, usuarioParaEditarId)
					.orElseThrow(() -> new NaoEncontradoException(NAO_ENCONTRADO));

			validaPerfil(perfil);

			if (usuarioEditado.getPerfil().equals(perfil)) {
				throw new RegraNegocioException("O perfil informado é o mesmo que o usuário já possui.");
			}

			usuarioEditado.setPerfil(perfil);

			return usuarioEditado;
		});
		Eventos.registrar("Perfil do usuário " + editado.getId() + ", " + editado.getPerfil() + " editado.");
		return editado;
	}

	public void desativar(Long usuarioParaDesativarId, Long usuarioLogadoId) {

		Usuario desativado = Transacao.executar(session -> {
			Usuario usuarioLogado = usuarioDAO.buscarPorId(session, usuarioLogadoId)
					.orElseThrow(() -> new NaoEncontradoException(NAO_ENCONTRADO));

			if (!usuarioLogado.ehAdministrador()) {
				throw new AcessoNegadoException();
			}

			Usuario usuario = usuarioDAO.buscarPorId(session, usuarioParaDesativarId)
					.orElseThrow(() -> new NaoEncontradoException(NAO_ENCONTRADO));

			if (!usuario.isAtivo()) {
				throw new RegraNegocioException("O usuário já está inativo.");
			}

			Instant agora = clock.instant();
			List<Reserva> reservasConfirmadas = reservaDao.buscarProximasDoUsuario(session, usuario.getId(), agora);
			for (Reserva reserva : reservasConfirmadas) {
				if (reserva.podeSerAlterada(agora))
					reserva.cancelar();
			}

			usuario.desativaUsuario();

			return usuario;
		});

		Eventos.registrar("Usuário " + desativado.getId() + " deletado.");
	}

	public void ativar(Long usuarioParaAtivarId, Long usuarioLogadoId) {

		Usuario ativado = Transacao.executar(session -> {
			Usuario usuarioLogado = usuarioDAO.buscarPorId(session, usuarioLogadoId)
					.orElseThrow(() -> new NaoEncontradoException(NAO_ENCONTRADO));

			if (!usuarioLogado.ehAdministrador()) {
				throw new AcessoNegadoException();
			}

			Usuario usuario = usuarioDAO.buscarPorId(session, usuarioParaAtivarId)
					.orElseThrow(() -> new NaoEncontradoException(NAO_ENCONTRADO));

			if (usuario.isAtivo()) {
				throw new RegraNegocioException("O usuário já está ativo.");
			}

			usuario.ativaUsuario();

			return usuario;
		});

		Eventos.registrar("Usuário " + ativado.getId() + " reativado.");
	}

	private void validaNome(String nome) {
		if (nome == null || nome.isBlank()) {
			throw new RegraNegocioException("O nome não pode ser vazio.");
		}
	}

	private void validaPerfil(Perfil perfil) {
		if (perfil == null || (!perfil.equals(Perfil.ADMINISTRADOR) && !perfil.equals(Perfil.COLABORADOR))) {
			throw new RegraNegocioException("O perfil deve ser um perfil valido.");
		}
	}

}
