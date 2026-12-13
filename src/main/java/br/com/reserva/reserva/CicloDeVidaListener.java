package br.com.reserva.reserva;

import java.time.Clock;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;
import javax.servlet.annotation.WebListener;

import br.com.reserva.comum.log.ContextoDeLog;

/*
 * Job da RN09: a cada 1 minuto marca NAO_COMPARECEU / CONCLUIDA.
 * Uma thread só; scheduleWithFixedDelay espera uma execução terminar antes de
 * contar o próximo minuto. O try/catch impede que um erro mate o agendamento
 * (no ScheduledExecutorService, uma exceção cancela as execuções seguintes).
 */
@WebListener
public class CicloDeVidaListener implements ServletContextListener {

	private static final Logger LOG = Logger.getLogger(CicloDeVidaListener.class.getName());
	private static final String ID_NO_LOG = "job-ciclo";

	private final Clock clock = Clock.systemUTC();
	private ScheduledExecutorService executor;
	private EstadoDoJob estado;

	@Override
	public void contextInitialized(ServletContextEvent sce) {
		ReservaService service = new ReservaService(clock);
		estado = new EstadoDoJob(clock.instant());
		if (sce != null) {
			sce.getServletContext().setAttribute(EstadoDoJob.ATRIBUTO, estado);
		}
		executor = Executors.newSingleThreadScheduledExecutor();

		executor.scheduleWithFixedDelay(() -> {
			ContextoDeLog.iniciar(ID_NO_LOG, null);
			try {
				int total = service.processarCicloDeVida();
				estado.registrarSucesso(clock.instant(), total);
				if (total > 0) {
					LOG.info("Ciclo de vida: " + total + " reserva(s) atualizada(s).");
				}
			} catch (Exception e) {
				estado.registrarFalha(clock.instant(), e);
				LOG.log(Level.SEVERE, "Falha no job de ciclo de vida", e);
			} finally {
				ContextoDeLog.limpar();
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

	/** Para os testes. */
	EstadoDoJob estado() {
		return estado;
	}
}
