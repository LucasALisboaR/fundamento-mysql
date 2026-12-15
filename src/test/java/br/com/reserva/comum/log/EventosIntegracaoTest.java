package br.com.reserva.comum.log;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import br.com.reserva.comum.excecoes.RegraNegocioException;
import br.com.reserva.comum.ReservaIntegracaoBase;
import br.com.reserva.reserva.Reserva;

/* Eventos de negócio vão para o logger br.com.reserva.eventos, só depois do commit. */
class EventosIntegracaoTest extends ReservaIntegracaoBase {

	private final Logger eventos = Logger.getLogger(Eventos.NOME);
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

	@BeforeEach
	void escutar() {
		eventos.addHandler(gravador);
	}

	@AfterEach
	void parar() {
		eventos.removeHandler(gravador);
	}

	@Test
	void reservaCriadaGeraUmEventoComIdSalaEUsuario() {
		Reserva r = reserva("2026-12-08T10:00", "2026-12-08T11:00");

		service.reservar(r);

		assertEquals(1, registros.size());
		assertEquals(Level.INFO, registros.get(0).getLevel());
		String mensagem = registros.get(0).getMessage();
		assertTrue(mensagem.startsWith("Reserva " + r.getId() + " criada na sala " + sala.getId()), mensagem);
		assertTrue(mensagem.endsWith("usuário " + usuario.getId() + "."), mensagem);
	}

	@Test
	void operacaoRecusadaNaoGeraEvento() {
		service.reservar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));
		registros.clear();

		assertThrows(RegraNegocioException.class,
				() -> service.reservar(reserva("2026-12-08T10:30", "2026-12-08T11:30")));

		assertTrue(registros.isEmpty());
	}

	@Test
	void cancelamentoECheckinGeramEventos() {
		Reserva futura = gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));
		Reserva agora = gravar(reserva("2026-12-07T09:00", "2026-12-07T10:00"));

		service.cancelar(futura.getId(), usuario);
		service.fazerCheckin(agora.getId(), usuario);

		assertEquals(List.of("Reserva " + futura.getId() + " cancelada pelo usuário " + usuario.getId() + ".",
				"Check-in na reserva " + agora.getId() + "."),
				registros.stream().map(LogRecord::getMessage).toList());
	}
}
