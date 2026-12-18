package br.com.reserva.listener;

import java.time.Clock;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;
import javax.servlet.annotation.WebListener;

import br.com.reserva.service.ReservaService;

@WebListener
public class CicloDeVidaListener implements ServletContextListener {

	private static final Logger LOG = Logger.getLogger(CicloDeVidaListener.class.getName());
	private ScheduledExecutorService executor;

	@Override
	public void contextInitialized(ServletContextEvent sce) {
		ReservaService reservaService = new ReservaService(Clock.systemUTC());
		executor = Executors.newSingleThreadScheduledExecutor();

		executor.scheduleWithFixedDelay(() -> {
			try {
				int totalDeReservasAlteradas = reservaService.processarCicloDeVida();
				if (totalDeReservasAlteradas > 0) {
					LOG.info("Ciclo de vida: " + totalDeReservasAlteradas + " reserva(s) atualizada(s).");
				}
			} catch (Exception e) {
				LOG.log(Level.SEVERE, "Falha no job de ciclo de vida", e);
			}
		}, 0, 1, TimeUnit.MINUTES);
	}

	@Override
	public void contextDestroyed(ServletContextEvent sce) {
		executor.shutdown();
		try {
			if (!executor.awaitTermination(10, TimeUnit.SECONDS)) {
				executor.shutdownNow();
			}
		} catch (InterruptedException e) {
			executor.shutdownNow();
			Thread.currentThread().interrupt();
		}
	}
}