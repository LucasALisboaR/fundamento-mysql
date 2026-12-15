package br.com.reserva.usuario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.hibernate.Session;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import br.com.reserva.comum.ReservaIntegracaoBase;
import br.com.reserva.comum.excecoes.RegraNegocioException;
import br.com.reserva.reserva.Reserva;
import br.com.reserva.reserva.enums.StatusReserva;
import br.com.reserva.usuario.enums.Perfil;

class UsuarioIntegracaoTest extends ReservaIntegracaoBase {

	private final UsuarioService usuarioService = new UsuarioService(clock);

	private Usuario admin;

	@BeforeEach
	void criarAdmin() {
		admin = gravarUsuario("Admin", Perfil.ADMINISTRADOR);
	}

	private Usuario usuarioNoBanco(Long id) {
		try (Session session = sessionFactory().openSession()) {
			return session.find(Usuario.class, id);
		}
	}

	private long contarUsuarios() {
		try (Session session = sessionFactory().openSession()) {
			return session.createQuery("select count(u) from Usuario u", Long.class).getSingleResult();
		}
	}

	private void assertRecusa(String mensagem, Executable acao) {
		RegraNegocioException e = assertThrows(RegraNegocioException.class, acao);
		assertEquals(mensagem, e.getMessage());
	}

	@Test
	void adminCriaUsuarioSemEspacosNasPontas() {
		Usuario criado = usuarioService.criar("  Maria Souza ", Perfil.COLABORADOR, admin.getId());

		Usuario noBanco = usuarioNoBanco(criado.getId());
		assertEquals("Maria Souza", noBanco.getNome());
		assertEquals(Perfil.COLABORADOR, noBanco.getPerfil());
	}

	@Test
	void adminCriaOutroAdministrador() {
		Usuario criado = usuarioService.criar("Carla", Perfil.ADMINISTRADOR, admin.getId());

		assertEquals(Perfil.ADMINISTRADOR, usuarioNoBanco(criado.getId()).getPerfil());
	}

	@Test
	void colaboradorNaoCria() {
		long antes = contarUsuarios();

		assertRecusa("Esta operação não é permitida.",
				() -> usuarioService.criar("Maria", Perfil.COLABORADOR, usuario.getId()));

		assertEquals(antes, contarUsuarios());
	}

	@Test
	void criarComLogadoInexistenteRecusa() {
		long antes = contarUsuarios();

		assertRecusa("Usuário não encontrado.", () -> usuarioService.criar("Maria", Perfil.COLABORADOR, 999_999L));

		assertEquals(antes, contarUsuarios());
	}

	@Test
	void criarComNomeNuloRecusa() {
		long antes = contarUsuarios();

		assertRecusa("O nome não pode ser vazio.",
				() -> usuarioService.criar(null, Perfil.COLABORADOR, admin.getId()));

		assertEquals(antes, contarUsuarios());
	}

	@Test
	void criarComNomeEmBrancoRecusa() {
		long antes = contarUsuarios();

		assertRecusa("O nome não pode ser vazio.",
				() -> usuarioService.criar("   ", Perfil.COLABORADOR, admin.getId()));

		assertEquals(antes, contarUsuarios());
	}

	@Test
	void criarSemPerfilRecusa() {
		long antes = contarUsuarios();

		assertRecusa("O perfil deve ser um perfil valido.", () -> usuarioService.criar("Maria", null, admin.getId()));

		assertEquals(antes, contarUsuarios());
	}

	@Test
	void usuarioTrocaOProprioNome() {
		usuarioService.editarNome("  Lucas L. ", usuario.getId());

		assertEquals("Lucas L.", usuarioNoBanco(usuario.getId()).getNome());
	}

	@Test
	void trocarNomeParaVazioRecusaENadaMuda() {
		assertRecusa("O nome não pode ser vazio.", () -> usuarioService.editarNome("", usuario.getId()));

		assertEquals("Lucas Lisboa", usuarioNoBanco(usuario.getId()).getNome());
	}

	@Test
	void trocarNomeDeUsuarioInexistenteRecusa() {
		assertRecusa("Usuário não encontrado.", () -> usuarioService.editarNome("Novo", 999_999L));
	}

	@Test
	void adminPromoveColaborador() {
		usuarioService.editarPerfil(Perfil.ADMINISTRADOR, usuario.getId(), admin.getId());

		assertEquals(Perfil.ADMINISTRADOR, usuarioNoBanco(usuario.getId()).getPerfil());
	}

	@Test
	void adminRebaixaOutroAdministrador() {
		Usuario outroAdmin = gravarUsuario("Carla", Perfil.ADMINISTRADOR);

		usuarioService.editarPerfil(Perfil.COLABORADOR, outroAdmin.getId(), admin.getId());

		assertEquals(Perfil.COLABORADOR, usuarioNoBanco(outroAdmin.getId()).getPerfil());
	}

	@Test
	void colaboradorNaoAlteraPerfil() {
		Usuario outro = gravarUsuario("Maria", Perfil.COLABORADOR);

		assertRecusa("Esta operação não é permitida.",
				() -> usuarioService.editarPerfil(Perfil.ADMINISTRADOR, outro.getId(), usuario.getId()));

		assertEquals(Perfil.COLABORADOR, usuarioNoBanco(outro.getId()).getPerfil());
	}

	@Test
	void colaboradorNaoSePromove() {
		assertRecusa("Esta operação não é permitida.",
				() -> usuarioService.editarPerfil(Perfil.ADMINISTRADOR, usuario.getId(), usuario.getId()));

		assertEquals(Perfil.COLABORADOR, usuarioNoBanco(usuario.getId()).getPerfil());
	}

	@Test
	void alterarParaOMesmoPerfilRecusa() {
		assertRecusa("O perfil informado é o mesmo que o usuário já possui.",
				() -> usuarioService.editarPerfil(Perfil.COLABORADOR, usuario.getId(), admin.getId()));
	}

	@Test
	void alterarPerfilSemPerfilRecusa() {
		assertRecusa("O perfil deve ser um perfil valido.",
				() -> usuarioService.editarPerfil(null, usuario.getId(), admin.getId()));

		assertEquals(Perfil.COLABORADOR, usuarioNoBanco(usuario.getId()).getPerfil());
	}

	@Test
	void alterarPerfilDeUsuarioInexistenteRecusa() {
		assertRecusa("Usuário não encontrado.",
				() -> usuarioService.editarPerfil(Perfil.ADMINISTRADOR, 999_999L, admin.getId()));
	}

	@Test
	void usuarioCriadoNasceAtivo() {
		Usuario criado = usuarioService.criar("Maria", Perfil.COLABORADOR, admin.getId());

		assertTrue(usuarioNoBanco(criado.getId()).isAtivo());
	}

	@Test
	void adminDesativaUsuarioSemApagarDoBanco() {
		Usuario maria = gravarUsuario("Maria", Perfil.COLABORADOR);

		usuarioService.desativar(maria.getId(), admin.getId());

		Usuario noBanco = usuarioNoBanco(maria.getId());
		assertFalse(noBanco.isAtivo());
		assertEquals("Maria", noBanco.getNome());
	}

	@Test
	void desativarCancelaAsReservasFuturas() {
		Reserva amanha = gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));
		Reserva semanaQueVem = gravar(reserva("2026-12-14T15:00", "2026-12-14T16:00"));

		usuarioService.desativar(usuario.getId(), admin.getId());

		assertFalse(usuarioNoBanco(usuario.getId()).isAtivo());
		assertEquals(StatusReserva.CANCELADA, statusNoBanco(amanha.getId()));
		assertEquals(StatusReserva.CANCELADA, statusNoBanco(semanaQueVem.getId()));
	}

	@Test
	void desativarNaoMexeNoHistoricoNemNoQueJaComecou() {
		Reserva concluida = gravar(new Reserva("Reunião", horario("2026-12-07T07:00"), horario("2026-12-07T08:00"), 5,
				StatusReserva.CONCLUIDA, horario("2026-12-07T07:05"), sala, usuario, null));
		Reserva emUso = gravar(new Reserva("Reunião", horario("2026-12-07T08:30"), horario("2026-12-07T09:30"), 5,
				StatusReserva.EM_USO, horario("2026-12-07T08:35"), sala, usuario, null));
		Reserva aguardandoCheckin = gravar(reserva("2026-12-07T08:45", "2026-12-07T10:00"));

		usuarioService.desativar(usuario.getId(), admin.getId());

		assertEquals(StatusReserva.CONCLUIDA, statusNoBanco(concluida.getId()));
		assertEquals(StatusReserva.EM_USO, statusNoBanco(emUso.getId()));
		assertEquals(StatusReserva.CONFIRMADA, statusNoBanco(aguardandoCheckin.getId()));
	}

	@Test
	void desativarNaoMexeNasReservasDeOutros() {
		Reserva doAdmin = gravar(new Reserva("Reunião", horario("2026-12-08T10:00"), horario("2026-12-08T11:00"), 5,
				StatusReserva.CONFIRMADA, null, sala, admin, null));
		Reserva doUsuario = gravar(reserva("2026-12-08T14:00", "2026-12-08T15:00"));

		usuarioService.desativar(usuario.getId(), admin.getId());

		assertEquals(StatusReserva.CONFIRMADA, statusNoBanco(doAdmin.getId()));
		assertEquals(StatusReserva.CANCELADA, statusNoBanco(doUsuario.getId()));
	}

	@Test
	void desativarUsuarioJaInativoRecusa() {
		Usuario maria = gravarUsuario("Maria", Perfil.COLABORADOR);
		usuarioService.desativar(maria.getId(), admin.getId());

		assertRecusa("O usuário já está inativo.", () -> usuarioService.desativar(maria.getId(), admin.getId()));
	}

	@Test
	void colaboradorNaoDesativaENadaMuda() {
		Usuario maria = gravarUsuario("Maria", Perfil.COLABORADOR);
		Reserva r = gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));

		assertRecusa("Esta operação não é permitida.",
				() -> usuarioService.desativar(maria.getId(), usuario.getId()));

		assertTrue(usuarioNoBanco(maria.getId()).isAtivo());
		assertReservaInalterada(r);
	}

	@Test
	void desativarUsuarioInexistenteRecusa() {
		assertRecusa("Usuário não encontrado.", () -> usuarioService.desativar(999_999L, admin.getId()));
	}

	@Test
	void adminReativaUsuarioDesativado() {
		Usuario maria = gravarUsuario("Maria", Perfil.COLABORADOR);
		usuarioService.desativar(maria.getId(), admin.getId());

		usuarioService.ativar(maria.getId(), admin.getId());

		assertTrue(usuarioNoBanco(maria.getId()).isAtivo());
	}

	@Test
	void reativarNaoRestauraAsReservasCanceladas() {
		Reserva r = gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));
		usuarioService.desativar(usuario.getId(), admin.getId());

		usuarioService.ativar(usuario.getId(), admin.getId());

		assertTrue(usuarioNoBanco(usuario.getId()).isAtivo());
		assertEquals(StatusReserva.CANCELADA, statusNoBanco(r.getId()));
	}

	@Test
	void ativarUsuarioJaAtivoRecusa() {
		Usuario maria = gravarUsuario("Maria", Perfil.COLABORADOR);

		assertRecusa("O usuário já está ativo.", () -> usuarioService.ativar(maria.getId(), admin.getId()));

		assertTrue(usuarioNoBanco(maria.getId()).isAtivo());
	}

	@Test
	void colaboradorNaoAtivaENadaMuda() {
		Usuario maria = gravarUsuario("Maria", Perfil.COLABORADOR);
		usuarioService.desativar(maria.getId(), admin.getId());

		assertRecusa("Esta operação não é permitida.", () -> usuarioService.ativar(maria.getId(), usuario.getId()));

		assertFalse(usuarioNoBanco(maria.getId()).isAtivo());
	}

	@Test
	void ativarUsuarioInexistenteRecusa() {
		assertRecusa("Usuário não encontrado.", () -> usuarioService.ativar(999_999L, admin.getId()));
	}
}
