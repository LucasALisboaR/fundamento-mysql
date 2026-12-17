package br.com.config;

import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;

public class HibernateUtils {
	private static final SessionFactory sessionFactory;

    static {
        try {
        	Configuration configuration = new Configuration().configure("hibernate.cfg.xml");
        	for (String chave : new String[] { "hibernate.connection.url",
        			"hibernate.connection.username", "hibernate.connection.password" }) {
        		String valor = System.getProperty(chave);
        		if (valor != null) {
        			configuration.setProperty(chave, valor);
        		}
        	}
        	if (configuration.getProperty("hibernate.connection.password") == null) {
        		String senha = System.getenv("MYSQL_ROOT_PASSWORD");
        		if (senha == null) {
        			throw new IllegalStateException("Defina a variável de ambiente MYSQL_ROOT_PASSWORD "
        					+ "com a mesma senha do .env (no Eclipse: Run Configurations > Tomcat > Environment).");
        		}
        		configuration.setProperty("hibernate.connection.password", senha);
        	}

        	sessionFactory = configuration.buildSessionFactory();

        } catch (Throwable ex) {
            System.err.println("Erro ao criar SessionFactory");
            throw new ExceptionInInitializerError(ex);
        }
    }

    public static SessionFactory getSessionFactory() {
        return sessionFactory;
    }

}
