package br.com.config;

import org.flywaydb.core.Flyway;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;

public class HibernateUtils {

    private static volatile SessionFactory sessionFactory;

    public static SessionFactory getSessionFactory() {
        if (sessionFactory == null) {
            synchronized (HibernateUtils.class) {
                if (sessionFactory == null) {
                    Configuration configuration = new Configuration().configure("hibernate.cfg.xml");
                    String url = configuration.getProperty("hibernate.connection.url");
                    String user = configuration.getProperty("hibernate.connection.username");
                    String password = configuration.getProperty("hibernate.connection.password");
                    sessionFactory = buildSessionFactory(configuration, url, user, password);
                }
            }
        }
        return sessionFactory;
    }

    public static SessionFactory buildSessionFactory(String url, String user, String password) {
        Configuration configuration = new Configuration().configure("hibernate.cfg.xml");
        configuration.setProperty("hibernate.connection.url", url);
        configuration.setProperty("hibernate.connection.username", user);
        configuration.setProperty("hibernate.connection.password", password);
        return buildSessionFactory(configuration, url, user, password);
    }

    private static SessionFactory buildSessionFactory(
            Configuration configuration, String url, String user, String password) {
        Flyway.configure()
                .dataSource(url, user, password)
                .locations("classpath:db/migration")
                .load()
                .migrate();
        registerEntities(configuration);
        return configuration.buildSessionFactory();
    }

    private static void registerEntities(Configuration configuration) {
        // Registre aqui cada @Entity que você criar em br.com.model:
        // configuration.addAnnotatedClass(Usuario.class);
    }

    public static void shutdown() {
        if (sessionFactory != null && !sessionFactory.isClosed()) {
            sessionFactory.close();
        }
    }
}
