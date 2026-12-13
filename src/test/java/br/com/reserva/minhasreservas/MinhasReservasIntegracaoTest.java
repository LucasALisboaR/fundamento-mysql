package br.com.reserva.minhasreservas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import br.com.reserva.agenda.ConsultaService;
import br.com.reserva.comum.ReservaIntegracaoBase;
import br.com.reserva.reserva.Reserva;
import br.com.reserva.reserva.StatusReserva;
import br.com.reserva.usuario.Perfil;

class MinhasReservasIntegracaoTest extends ReservaIntegracaoBase {

	private final ConsultaService consulta = new ConsultaService();

	private List<Reserva> proximas() {
		return consulta.listarProximasDoUsuario(usuario, clock.instant());
	}

	private List<Long> idsDasProximas() {
		return proximas().stream().map(Reserva::getId).toList();
	}

	private Reserva gravarComStatus(String inicio, String fim, StatusReserva status) {
		Reserva r = reserva(inicio, fim);
		r.setStatus(status);
		return gravar(r);
	}

	@Test
	void voltamEmOrdemCronologica() {
		Reserva quinta = gravar(reserva("2026-12-10T10:00", "2026-12-10T11:00"));
		Reserva terca = gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));

		assertEquals(List.of(terca.getId(), quinta.getId()), idsDasProximas());
	}

	@Test
	void reservaQueComecouENaoTerminouAparece() {
		Reserva emAndamento = gravar(reserva("2026-12-07T08:30", "2026-12-07T09:30"));

		assertEquals(List.of(emAndamento.getId()), idsDasProximas());
	}

	@Test
	void reservaQueTerminouAgoraNaoAparece() {
		gravar(reserva("2026-12-07T08:00", "2026-12-07T09:00"));

		assertTrue(proximas().isEmpty());
	}

	@Test
	void emUsoAparece() {
		Reserva emUso = gravarComStatus("2026-12-07T08:30", "2026-12-07T09:30", StatusReserva.EM_USO);

		assertEquals(List.of(emUso.getId()), idsDasProximas());
	}

	@Test
	void canceladaNoFuturoNaoAparece() {
		gravarComStatus("2026-12-08T10:00", "2026-12-08T11:00", StatusReserva.CANCELADA);

		assertTrue(proximas().isEmpty());
	}

	@Test
	void reservaDeOutroUsuarioNaoAparece() {
		Reserva deOutro = reserva("2026-12-08T10:00", "2026-12-08T11:00");
		deOutro.setUsuario(gravarUsuario("Outro", Perfil.COLABORADOR));
		gravar(deOutro);

		assertTrue(proximas().isEmpty());
	}

	@Test
	void salaPodeSerLidaDepoisQueASessaoFecha() {
		gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));

		Reserva r = proximas().get(0);

		assertEquals("Sala Integração", r.getSala().getNome());
		assertEquals(SP, r.getSala().getFuso());
	}
}
