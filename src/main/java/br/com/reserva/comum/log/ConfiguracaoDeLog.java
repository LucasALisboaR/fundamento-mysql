package br.com.reserva.comum.log;

import java.util.logging.ConsoleHandler;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;

public class ConfiguracaoDeLog implements ServletContextListener {

	private static final Logger APLICACAO = Logger.getLogger("br.com.reserva");
	private static final Logger CONSULTAS_LENTAS = Logger.getLogger("org.hibernate.SQL_SLOW");
	private static final Logger HIBERNATE = Logger.getLogger("org.hibernate");
	private static final Logger C3P0 = Logger.getLogger("com.mchange");

	private static Handler console;

	@Override
	public void contextInitialized(ServletContextEvent sce) {
		configurar();
		APLICACAO.info("Log configurado (formato: data nível [req usuario] logger - mensagem).");
	}

	@Override
	public void contextDestroyed(ServletContextEvent sce) {
		remover();
	}

	public static synchronized void configurar() {
		remover();
		console = new ConsoleHandler();
		console.setFormatter(new FormatoDeLog());
		console.setLevel(Level.ALL);

		usarConsole(APLICACAO, Level.INFO);
		usarConsole(CONSULTAS_LENTAS, Level.INFO);
		HIBERNATE.setLevel(Level.WARNING);
		C3P0.setLevel(Level.WARNING);
	}

	private static void usarConsole(Logger logger, Level nivel) {
		logger.setLevel(nivel);
		logger.setUseParentHandlers(false);
		logger.addHandler(console);
	}

	private static synchronized void remover() {
		if (console != null) {
			APLICACAO.removeHandler(console);
			CONSULTAS_LENTAS.removeHandler(console);
			console.close();
			console = null;
		}
	}
}
