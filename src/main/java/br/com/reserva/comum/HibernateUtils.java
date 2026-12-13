package br.com.reserva.comum;

import java.util.logging.Level;
import java.util.logging.Logger;

import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;

public class HibernateUtils {
	private static final Logger LOG = Logger.getLogger(HibernateUtils.class.getName());
	private static final SessionFactory sessionFactory;

    static {
        try {
        	Configuration configuration = new Configuration().configure("hibernate.cfg.xml");
        	// Os testes apontam para o MySQL do Testcontainers via System.getProperty.
        	for (String chave : new String[] { "hibernate.connection.url",
        			"hibernate.connection.username", "hibernate.connection.password" }) {
        		String valor = System.getProperty(chave);
        		if (valor != null) {
        			configuration.setProperty(chave, valor);
        		}
        	}
        	// A senha não fica no hibernate.cfg.xml: vem da mesma variável do .env do Docker.
        	if (configuration.getProperty("hibernate.connection.password") == null) {
        		String senha = System.getenv("MYSQL_ROOT_PASSWORD");
        		if (senha == null) {
        			throw new IllegalStateException("Defina a variável de ambiente MYSQL_ROOT_PASSWORD "
        					+ "com a mesma senha do .env (no Eclipse: Run Configurations > Tomcat > Environment).");
        		}
        		configuration.setProperty("hibernate.connection.password", senha);
        	}

        	sessionFactory = configuration.buildSessionFactory();
        	LOG.info("SessionFactory criada: " + configuration.getProperty("hibernate.connection.url"));

        } catch (Throwable ex) {
            LOG.log(Level.SEVERE, "Erro ao criar a SessionFactory: " + ex.getMessage(), ex);
            throw new ExceptionInInitializerError(ex);
        }
    }

    public static SessionFactory getSessionFactory() {
        return sessionFactory;
    }

}
