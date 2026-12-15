package br.com.reserva.comum;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import br.com.reserva.comum.excecoes.RegraNegocioException;
import br.com.reserva.usuario.Usuario;
import br.com.reserva.usuario.enums.Perfil;

/*
 * A Transacao substituiu o try/commit/rollback copiado nos services.
 * Estes testes fixam o contrato dela no banco real.
 */
class TransacaoIntegracaoTest extends IntegracaoMySqlTest {

	@BeforeEach
	void limpar() {
		limparBanco();
	}

	@Test
	void trabalhoSemErroEGravado() {
		Transacao.executarSemRetorno(session -> session.persist(new Usuario("Ana", Perfil.COLABORADOR)));

		assertEquals(1, contarUsuarios());
	}

	@Test
	void excecaoDesfazTudoERelancaAMesmaExcecao() {
		RegraNegocioException erro = new RegraNegocioException("Falhou de propósito.");

		RegraNegocioException lancada = assertThrows(RegraNegocioException.class,
				() -> Transacao.executarSemRetorno(session -> {
					session.persist(new Usuario("Ana", Perfil.COLABORADOR));
					session.flush();
					throw erro;
				}));

		assertSame(erro, lancada);
		assertEquals(0, contarUsuarios());
	}

	@Test
	void setRollbackOnlyDesfazSemLancarEDevolveOResultado() {
		String resultado = Transacao.executar(session -> {
			session.persist(new Usuario("Ana", Perfil.COLABORADOR));
			session.flush();
			session.getTransaction().setRollbackOnly();
			return "conflitos";
		});

		assertEquals("conflitos", resultado);
		assertEquals(0, contarUsuarios());
	}

	private long contarUsuarios() {
		return Transacao.ler(session -> session.createQuery("select count(u) from Usuario u", Long.class)
				.getSingleResult());
	}
}
