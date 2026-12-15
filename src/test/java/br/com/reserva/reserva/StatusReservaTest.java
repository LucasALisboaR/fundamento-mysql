package br.com.reserva.reserva;

// Os "assert" são as verificações do teste: se a condição falhar, o teste fica vermelho.
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import br.com.reserva.reserva.enums.StatusReserva;

/*
 * Convenções de teste usadas no projeto:
 * - A classe de teste fica no MESMO pacote da classe testada, mas em src/test/java.
 * - O nome é <ClasseTestada>Test.
 * - Cada método com @Test é um teste independente; o JUnit roda todos.
 * - Os métodos não precisam ser public (no JUnit 5, package-private basta).
 * - Estrutura de cada teste: preparar -> executar -> verificar (Arrange / Act / Assert).
 */
@DisplayName("RN08 - Transições de status da reserva")
class StatusReservaTest {

	// ---------------------------------------------------------------------
	// 1) Teste simples: um caso, um assert.
	// ---------------------------------------------------------------------
	@Test
	@DisplayName("CONFIRMADA pode ir para EM_USO (check-in)")
	void confirmadaPodeIrParaEmUso() {
		// preparar
		StatusReserva atual = StatusReserva.CONFIRMADA;

		// executar
		boolean resultado = atual.podeIrPara(StatusReserva.EM_USO);

		// verificar (a mensagem só aparece se o teste falhar)
		assertTrue(resultado, "CONFIRMADA -> EM_USO deveria ser permitido");
	}

	// ---------------------------------------------------------------------
	// 2) Teste parametrizado com @CsvSource: o MESMO teste roda para cada
	//    linha. Cada linha vira um teste separado no relatório do JUnit.
	//    O JUnit converte o texto "CONFIRMADA" para o enum automaticamente.
	// ---------------------------------------------------------------------
	@ParameterizedTest(name = "{0} -> {1} é permitido")
	@CsvSource({
		"CONFIRMADA, EM_USO",
		"CONFIRMADA, CANCELADA",
		"CONFIRMADA, NAO_COMPARECEU",
		"EM_USO,     CONCLUIDA"
	})
	void transicoesPermitidas(StatusReserva origem, StatusReserva destino) {
		assertTrue(origem.podeIrPara(destino));
	}

	@ParameterizedTest(name = "{0} -> {1} é rejeitado")
	@CsvSource({
		"CONFIRMADA, CONCLUIDA",   // pular etapa
		"CONFIRMADA, CONFIRMADA",  // mesmo status não é transição
		"EM_USO,     CANCELADA",   // RN10: só cancela antes do início
		"EM_USO,     NAO_COMPARECEU",
		"EM_USO,     CONFIRMADA",  // voltar atrás
		"EM_USO,     EM_USO"
	})
	void transicoesProibidas(StatusReserva origem, StatusReserva destino) {
		assertFalse(origem.podeIrPara(destino));
	}

	// ---------------------------------------------------------------------
	// 3) Teste parametrizado com @EnumSource: roda uma vez para cada valor
	//    do enum listado em "names". Dentro, um laço testa todos os destinos.
	// ---------------------------------------------------------------------
	@ParameterizedTest(name = "{0} é estado final")
	@EnumSource(value = StatusReserva.class, names = { "CONCLUIDA", "CANCELADA", "NAO_COMPARECEU" })
	void estadoFinalNaoVaiParaLugarNenhum(StatusReserva finalizado) {
		for (StatusReserva destino : StatusReserva.values()) {
			assertFalse(finalizado.podeIrPara(destino), finalizado + " -> " + destino + " deveria ser rejeitado");
		}
	}
}
