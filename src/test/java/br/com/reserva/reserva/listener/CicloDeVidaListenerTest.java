package br.com.reserva.reserva.listener;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import org.hibernate.Session;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import br.com.reserva.comum.IntegracaoMySqlTest;
import br.com.reserva.reserva.Reserva;
import br.com.reserva.reserva.enums.StatusReserva;
import br.com.reserva.sala.Sala;
import br.com.reserva.usuario.Usuario;
import br.com.reserva.usuario.enums.Perfil;

class CicloDeVidaListenerTest extends IntegracaoMySqlTest {
	private final Logger loggerDoListener = Logger.getLogger(CicloDeVidaListener.class.getName());
	private final List<LogRecord> registros = new CopyOnWriteArrayList<>();
	
	private final Handler gravador = new Handler() {
		@Override
		public void publish(LogRecord record) {
			registros.add(record);
		}

		@Override
		public void flush() {
		}

		@Override
		public void close() {
		}
	};

	private final CicloDeVidaListener listener = new CicloDeVidaListener();
	private boolean listenerIniciado;

	private Sala sala;
	private Usuario usuario;

	@BeforeEach
	void preparar() {
		limparBanco();
		loggerDoListener.addHandler(gravador);

		sala = new Sala("Sala Job", 10, ZoneId.of("America/Sao_Paulo"), LocalTime.of(7, 0), LocalTime.of(20, 0));
		usuario = new Usuario("Dono", Perfil.COLABORADOR);
		try (Session session = sessionFactory().openSession()) {
			session.beginTransaction();
			session.persist(sala);
			session.persist(usuario);
			session.getTransaction().commit();
		}
	}

	@AfterEach
	void limpar() {
		if (listenerIniciado) {
			listener.contextDestroyed(null);
		}
		loggerDoListener.removeHandler(gravador);
	}

	@Test
	void aoSubirAAplicacaoOJobMarcaNaoCompareceuERegistraNoLog() throws Exception {
		Instant inicio = Instant.now().minus(30, ChronoUnit.MINUTES).truncatedTo(ChronoUnit.MINUTES);
		Reserva r = new Reserva("Ninguém veio", inicio, inicio.plus(1, ChronoUnit.HOURS), 3, StatusReserva.CONFIRMADA,
				null, sala, usuario, null);
		try (Session session = sessionFactory().openSession()) {
			session.beginTransaction();
			session.persist(r);
			session.getTransaction().commit();
		}

		listener.contextInitialized(null);
		listenerIniciado = true;

		LogRecord registro = esperarRegistro(Duration.ofSeconds(10));

		assertEquals(Level.INFO, registro.getLevel());
		assertEquals("Ciclo de vida: 1 reserva(s) atualizada(s).", registro.getMessage());
		assertEquals(StatusReserva.NAO_COMPARECEU, statusNoBanco(r.getId()));
	}

	@Test
	void cadaExecucaoFicaRegistradaParaOHealth() throws Exception {
		listener.contextInitialized(null);
		listenerIniciado = true;

		Instant limite = Instant.now().plus(Duration.ofSeconds(10));
		while (listener.estado().ultimoSucesso() == null && Instant.now().isBefore(limite)) {
			Thread.sleep(100);
		}

		assertTrue(listener.estado().ultimoSucesso() != null, "O job não registrou a execução");
		assertTrue(listener.estado().ultima().sucesso());
		assertEquals(0, listener.estado().ultima().atualizadas());
	}

	@Test
	void aoDerrubarAAplicacaoOJobParaSemTravar() {
		listener.contextInitialized(null);
		listenerIniciado = false;

		assertTimeoutPreemptively(Duration.ofSeconds(15), () -> listener.contextDestroyed(null));
	}

	private LogRecord esperarRegistro(Duration prazo) throws InterruptedException {
		Instant limite = Instant.now().plus(prazo);
		while (registros.isEmpty() && Instant.now().isBefore(limite)) {
			Thread.sleep(100);
		}
		assertTrue(!registros.isEmpty(), "O job não registrou nada no log em " + prazo.getSeconds() + " s");
		return registros.get(0);
	}

	private StatusReserva statusNoBanco(Long reservaId) {
		try (Session session = sessionFactory().openSession()) {
			return session.find(Reserva.class, reservaId).getStatus();
		}
	}
}
