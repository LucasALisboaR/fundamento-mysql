package br.com.reserva.comum;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.testcontainers.mysql.MySQLContainer;
import org.testcontainers.utility.MountableFile;

public abstract class IntegracaoMySqlTest {

	protected static final MySQLContainer MYSQL = new MySQLContainer("mysql:8.2").withDatabaseName("reserva_salas")
			.withCopyFileToContainer(MountableFile.forHostPath("docker/init/01-reserva-salas.sql"),
					"/docker-entrypoint-initdb.d/01-reserva-salas.sql")
			.withUrlParam("useSSL", "false").withUrlParam("allowPublicKeyRetrieval", "true")
			.withUrlParam("serverTimezone", "UTC");

	static {
		MYSQL.start();
		System.setProperty("hibernate.connection.url", MYSQL.getJdbcUrl());
		System.setProperty("hibernate.connection.username", MYSQL.getUsername());
		System.setProperty("hibernate.connection.password", MYSQL.getPassword());
	}

	protected static SessionFactory sessionFactory() {
		return HibernateUtils.getSessionFactory();
	}

	protected static void limparBanco() {
		try (Session session = sessionFactory().openSession()) {
			session.beginTransaction();
			for (String tabela : new String[] { "reserva", "serie_reserva", "bloqueio", "sala_recurso", "recurso",
					"sala", "usuario" }) {
				session.createNativeQuery("DELETE FROM " + tabela).executeUpdate();
			}
			session.getTransaction().commit();
		}
	}
}
