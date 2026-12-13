package br.com.reserva.comum;

import java.util.function.Consumer;
import java.util.function.Function;

import org.hibernate.Session;
import org.hibernate.Transaction;

/*
 * Ponto único de abertura de Session e transação.
 *
 * Antes, cada service repetia: openSession → beginTransaction → try → commit
 * → catch → rollback → relança. Agora o service só escreve o trabalho:
 *
 *   return Transacao.executar(session -> { ... return resultado; });
 *
 * Regras (as mesmas de antes):
 * - qualquer RuntimeException faz rollback e é relançada sem embrulho
 *   (os testes conferem a mensagem da RegraNegocioException);
 * - para desfazer sem lançar exceção (ex.: edição de série com conflito, que
 *   precisa devolver a lista de conflitos), o trabalho chama
 *   session.getTransaction().setRollbackOnly();
 * - DAOs recebem a Session e não capturam exceções.
 */
public final class Transacao {

	private Transacao() {
	}

	/** Executa o trabalho numa transação e devolve o resultado. */
	public static <T> T executar(Function<Session, T> trabalho) {
		try (Session session = HibernateUtils.getSessionFactory().openSession()) {
			Transaction tx = session.beginTransaction();
			try {
				T resultado = trabalho.apply(session);
				if (tx.getRollbackOnly()) {
					tx.rollback();
				} else {
					tx.commit();
				}
				return resultado;
			} catch (RuntimeException e) {
				if (tx.isActive()) {
					tx.rollback();
				}
				throw e;
			}
		}
	}

	/** Igual a {@link #executar(Function)}, para trabalho sem resultado. */
	public static void executarSemRetorno(Consumer<Session> trabalho) {
		executar(session -> {
			trabalho.accept(session);
			return null;
		});
	}

	/** Só leitura: abre uma Session sem transação (como as consultas faziam antes). */
	public static <T> T ler(Function<Session, T> leitura) {
		try (Session session = HibernateUtils.getSessionFactory().openSession()) {
			return leitura.apply(session);
		}
	}
}
