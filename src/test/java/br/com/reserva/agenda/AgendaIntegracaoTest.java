package br.com.reserva.agenda;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import br.com.reserva.agenda.records.AgendaDoDia;
import br.com.reserva.bloqueio.Bloqueio;
import br.com.reserva.comum.ReservaIntegracaoBase;
import br.com.reserva.reserva.Reserva;
import br.com.reserva.reserva.enums.StatusReserva;
import br.com.reserva.sala.Sala;
import br.com.reserva.sala.SalaService;
import br.com.reserva.usuario.Usuario;
import br.com.reserva.usuario.UsuarioService;
import br.com.reserva.usuario.enums.Perfil;

class AgendaIntegracaoTest extends ReservaIntegracaoBase {

	private static final LocalDate DIA_8 = LocalDate.of(2026, 12, 8);

	private final AgendaService agenda = new AgendaService(clock);
	private final SalaService salas = new SalaService(clock);
	private final UsuarioService usuarios = new UsuarioService(clock);

	private List<Long> idsDasReservasDoDia8() {
		return agenda.carregar(sala.getId(), DIA_8).reservas().stream().map(Reserva::getId).toList();
	}

	private Reserva gravarComStatus(String inicioLocal, String fimLocal, StatusReserva status) {
		Reserva r = reserva(inicioLocal, fimLocal);
		r.setStatus(status);
		return gravar(r);
	}

	@Test
	void listaAsReservasDoDiaEmOrdemComQualquerStatus() {
		Reserva tarde = gravar(reserva("2026-12-08T15:00", "2026-12-08T16:00"));
		Reserva cancelada = gravarComStatus("2026-12-08T08:00", "2026-12-08T09:00", StatusReserva.CANCELADA);
		Reserva manha = gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));

		assertEquals(List.of(cancelada.getId(), manha.getId(), tarde.getId()), idsDasReservasDoDia8());
	}

	@Test
	void oDiaEhContadoNoFusoDaSalaENaoEmUtc() {
		Reserva noiteEmSP = gravar(reserva("2026-12-08T21:00", "2026-12-08T22:00"));
		gravar(reserva("2026-12-09T07:00", "2026-12-09T08:00"));
		gravar(reserva("2026-12-07T21:00", "2026-12-07T22:00"));

		assertEquals(List.of(noiteEmSP.getId()), idsDasReservasDoDia8());
	}

	@Test
	void naoListaReservaDeOutraSala() {
		Sala salaB = gravarSala("Sala B");
		Reserva daSalaB = reserva("2026-12-08T10:00", "2026-12-08T11:00");
		daSalaB.setSala(salaB);
		gravar(daSalaB);

		assertEquals(List.of(), idsDasReservasDoDia8());
	}

	@Test
	void nomeDoDonoFicaAcessivelDepoisDeFecharASessao() {
		gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));

		Reserva lida = agenda.carregar(sala.getId(), DIA_8).reservas().get(0);

		assertEquals("Lucas Lisboa", lida.getUsuario().getNome());
	}

	@Test
	void listaBloqueiosQueTocamODia() {
		gravarBloqueio(sala, "2026-12-08T10:00", "2026-12-08T12:00");
		gravarBloqueio(sala, "2026-12-07T15:00", "2026-12-10T12:00");
		gravarBloqueio(sala, "2026-12-09T10:00", "2026-12-09T12:00");
		gravarBloqueio(gravarSala("Sala B"), "2026-12-08T10:00", "2026-12-08T12:00");

		List<Bloqueio> doDia = agenda.carregar(sala.getId(), DIA_8).bloqueios();

		assertEquals(2, doDia.size());
		assertEquals(horario("2026-12-07T15:00"), doDia.get(0).getInicioUtc());
		assertEquals(horario("2026-12-08T10:00"), doDia.get(1).getInicioUtc());
	}

	@Test
	void listaSalasEmOrdemAlfabetica() {
		gravarSala("Auditório");

		List<String> nomes = agenda.carregar(null, DIA_8).salas().stream().map(Sala::getNome).toList();

		assertEquals(List.of("Auditório", "Sala Integração"), nomes);
	}

	@Test
	void listaUsuariosEmOrdemAlfabetica() {
		gravarUsuario("Bruno Admin", Perfil.ADMINISTRADOR);

		List<String> nomes = usuarios.listarTodos().stream().map(Usuario::getNome).toList();

		assertEquals(List.of("Bruno Admin", "Lucas Lisboa"), nomes);
	}

	@Test
	void buscaSalaEUsuarioPeloId() {
		assertEquals("Sala Integração", salas.buscar(sala.getId()).orElseThrow().getNome());
		assertEquals("Lucas Lisboa", usuarios.buscar(usuario.getId()).orElseThrow().getNome());
	}

	@Test
	void devolveVazioQuandoOIdNaoExiste() {
		assertTrue(salas.buscar(999_999L).isEmpty());
		assertTrue(usuarios.buscar(999_999L).isEmpty());
	}

	@Test
	void semSalaPedidaMostraAPrimeiraEmOrdemAlfabetica() {
		Sala auditorio = gravarSala("Auditório");

		assertEquals(auditorio.getId(), agenda.carregar(null, DIA_8).sala().getId());
		assertEquals(auditorio.getId(), agenda.carregar(999_999L, DIA_8).sala().getId());
		assertEquals(sala.getId(), agenda.carregar(sala.getId(), DIA_8).sala().getId());
	}

	@Test
	void semDiaPedidoMostraHojeNoFusoDaSala() {
		// Relógio: 07/12 12:00 UTC = 07/12 09:00 em São Paulo.
		assertEquals(LocalDate.of(2026, 12, 7), agenda.carregar(sala.getId(), null).dia());
	}

	@Test
	void semNenhumaSalaCadastradaNaoHaSalaEscolhida() {
		limparBanco();

		AgendaDoDia vazia = agenda.carregar(null, DIA_8);

		assertTrue(vazia.salas().isEmpty());
		assertNull(vazia.sala());
	}
}
