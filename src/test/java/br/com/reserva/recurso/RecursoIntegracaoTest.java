package br.com.reserva.recurso;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.hibernate.Session;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import br.com.reserva.comum.ReservaIntegracaoBase;
import br.com.reserva.comum.excecoes.RegraNegocioException;
import br.com.reserva.usuario.Usuario;
import br.com.reserva.usuario.enums.Perfil;

class RecursoIntegracaoTest extends ReservaIntegracaoBase {

	private final RecursoService recursoService = new RecursoService();

	private Usuario admin;

	@BeforeEach
	void criarAdmin() {
		admin = gravarUsuario("Admin", Perfil.ADMINISTRADOR);
	}

	private String nomeNoBanco(Long id) {
		try (Session session = sessionFactory().openSession()) {
			return session.find(Recurso.class, id).getNome();
		}
	}

	private long contarRecursos() {
		try (Session session = sessionFactory().openSession()) {
			return session.createQuery("select count(r) from Recurso r", Long.class).getSingleResult();
		}
	}

	private void assertRecusa(String mensagem, Executable acao) {
		RegraNegocioException e = assertThrows(RegraNegocioException.class, acao);
		assertEquals(mensagem, e.getMessage());
	}

	@Test
	void adminCriaRecursoSemEspacosNasPontas() {
		Recurso tv = recursoService.criar("  TV ", admin);

		assertEquals("TV", nomeNoBanco(tv.getId()));
	}

	@Test
	void colaboradorNaoCria() {
		assertRecusa("Esta operação não é permitida.", () -> recursoService.criar("TV", usuario));

		assertEquals(0, contarRecursos());
	}

	@Test
	void nomeEmBrancoRecusa() {
		assertRecusa("O nome do recurso não pode ser vazio.", () -> recursoService.criar("   ", admin));

		assertEquals(0, contarRecursos());
	}

	@Test
	void nomeRepetidoRecusaMesmoComOutraCaixaOuEspacos() {
		gravarRecurso("TV");

		assertRecusa("Já existe um recurso com nome informado.", () -> recursoService.criar(" tv", admin));

		assertEquals(1, contarRecursos());
	}

	@Test
	void adminRenomeia() {
		Recurso tv = gravarRecurso("TV");

		recursoService.alterar(tv.getId(), "Televisão", admin);

		assertEquals("Televisão", nomeNoBanco(tv.getId()));
	}

	@Test
	void renomearParaOProprioNomeNaoAcusaRepetido() {
		Recurso tv = gravarRecurso("TV");

		recursoService.alterar(tv.getId(), "TV", admin);

		assertEquals("TV", nomeNoBanco(tv.getId()));
	}

	@Test
	void renomearParaNomeDeOutroRecusa() {
		gravarRecurso("Projetor");
		Recurso tv = gravarRecurso("TV");

		assertRecusa("Já existe um recurso com nome informado.",
				() -> recursoService.alterar(tv.getId(), "Projetor", admin));

		assertEquals("TV", nomeNoBanco(tv.getId()));
	}

	@Test
	void alterarRecursoInexistente() {
		assertRecusa("Recurso não encontrado.", () -> recursoService.alterar(999L, "TV", admin));
	}

	@Test
	void excluiRecursoSemUso() {
		Recurso tv = gravarRecurso("TV");

		recursoService.excluir(tv.getId(), admin);

		assertEquals(0, contarRecursos());
	}

	@Test
	void recursoEmUsoNaoPodeSerExcluido() {
		Recurso tv = gravarRecurso("TV");
		gravarSala("Alfa", 10, tv);

		assertRecusa("O recurso está em uso e não pode ser excluído.",
				() -> recursoService.excluir(tv.getId(), admin));

		assertEquals(1, contarRecursos());
	}

	@Test
	void colaboradorNaoExclui() {
		Recurso tv = gravarRecurso("TV");

		assertRecusa("Esta operação não é permitida.", () -> recursoService.excluir(tv.getId(), usuario));

		assertEquals(1, contarRecursos());
	}
}
