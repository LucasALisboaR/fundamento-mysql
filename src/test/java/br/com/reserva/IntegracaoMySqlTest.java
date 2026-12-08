package br.com.reserva;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.testcontainers.mysql.MySQLContainer;
import org.testcontainers.utility.MountableFile;

import br.com.config.HibernateUtils;

/*
 * Base dos testes de integração: sobe UM MySQL 8 em Docker para toda a
 * execução dos testes e aponta o HibernateUtils para ele.
 *
 * Por que um container "singleton" (bloco static) e não @Container por classe?
 * O SessionFactory do HibernateUtils é static e só é criado uma vez. Se cada
 * classe de teste subisse e derrubasse o seu container, a segunda classe
 * ficaria com um SessionFactory apontando para um banco que já morreu.
 * O Testcontainers (Ryuk) remove o container ao fim da JVM.
 *
 * O schema vem do MESMO script de produção (docker/init), então se uma
 * entidade divergir do SQL o hbm2ddl.auto=validate falha aqui também.
 *
 * Uso: class MeuTest extends IntegracaoMySqlTest { ... } e chame
 * limparBanco() no @BeforeEach para cada teste começar do zero.
 */
public abstract class IntegracaoMySqlTest {

	protected static final MySQLContainer MYSQL = new MySQLContainer("mysql:8.2")
			.withDatabaseName("reserva_salas")
			.withCopyFileToContainer(
					MountableFile.forHostPath("docker/init/01-reserva-salas.sql"),
					"/docker-entrypoint-initdb.d/01-reserva-salas.sql")
			.withUrlParam("useSSL", "false")
			.withUrlParam("allowPublicKeyRetrieval", "true")
			.withUrlParam("serverTimezone", "UTC");

	static {
		MYSQL.start();
		// Precisa acontecer ANTES do primeiro uso de HibernateUtils,
		// pois é no carregamento dela que o SessionFactory é criado.
		System.setProperty("hibernate.connection.url", MYSQL.getJdbcUrl());
		System.setProperty("hibernate.connection.username", MYSQL.getUsername());
		System.setProperty("hibernate.connection.password", MYSQL.getPassword());
	}

	protected static SessionFactory sessionFactory() {
		return HibernateUtils.getSessionFactory();
	}

	/** Apaga os dados de todas as tabelas (filhas antes das mães). */
	protected static void limparBanco() {
		try (Session session = sessionFactory().openSession()) {
			session.beginTransaction();
			for (String tabela : new String[] { "reserva", "serie_reserva", "bloqueio",
					"sala_recurso", "recurso", "sala", "usuario" }) {
				session.createNativeQuery("DELETE FROM " + tabela).executeUpdate();
			}
			session.getTransaction().commit();
		}
	}
}
