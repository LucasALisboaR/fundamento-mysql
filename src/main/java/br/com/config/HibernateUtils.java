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