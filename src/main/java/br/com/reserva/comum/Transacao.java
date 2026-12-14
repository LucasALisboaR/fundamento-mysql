package br.com.reserva.comum;

import java.util.function.Consumer;
import java.util.function.Function;

import org.hibernate.Session;
import org.hibernate.Transaction;

public final class Transacao {

	private Transacao() {
	}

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

	public static void executarSemRetorno(Consumer<Session> trabalho) {
		executar(session -> {
			trabalho.accept(session);
			return null;
		});
	}

	public static <T> T ler(Function<Session, T> leitura) {
		try (Session session = HibernateUtils.getSessionFactory().openSession()) {
			return leitura.apply(session);
		}
	}
}
