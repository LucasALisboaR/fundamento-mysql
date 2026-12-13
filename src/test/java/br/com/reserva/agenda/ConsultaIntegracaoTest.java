package br.com.reserva.agenda;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import br.com.reserva.bloqueio.Bloqueio;
import br.com.reserva.comum.ReservaIntegracaoBase;
import br.com.reserva.reserva.Reserva;
import br.com.reserva.reserva.StatusReserva;
import br.com.reserva.sala.Sala;
import br.com.reserva.usuario.Perfil;
import br.com.reserva.usuario.Usuario;

class ConsultaIntegracaoTest extends ReservaIntegracaoBase {

	private static final LocalDate DIA_8 = LocalDate.of(2026, 12, 8);

	private final ConsultaService consulta = new ConsultaService();

	private List<Long> idsDasReservasDoDia8() {
		return consulta.listarReservasDoDia(sala, DIA_8).stream().map(Reserva::getId).toList();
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

		Reserva lida = consulta.listarReservasDoDia(sala, DIA_8).get(0);

		assertEquals("Lucas Lisboa", lida.getUsuario().getNome());
	}

	@Test
	void listaBloqueiosQueTocamODia() {
		gravarBloqueio(sala, "2026-12-08T10:00", "2026-12-08T12:00");
		gravarBloqueio(sala, "2026-12-07T15:00", "2026-12-10T12:00");
		gravarBloqueio(sala, "2026-12-09T10:00", "2026-12-09T12:00");
		gravarBloqueio(gravarSala("Sala B"), "2026-12-08T10:00", "2026-12-08T12:00");

		List<Bloqueio> doDia = consulta.listarBloqueiosDoDia(sala, DIA_8);

		assertEquals(2, doDia.size());
		assertEquals(horario("2026-12-07T15:00"), doDia.get(0).getInicioUtc());
		assertEquals(horario("2026-12-08T10:00"), doDia.get(1).getInicioUtc());
	}

	@Test
	void listaSalasEmOrdemAlfabetica() {
		gravarSala("Auditório");

		List<String> nomes = consulta.listarSalas().stream().map(Sala::getNome).toList();

		assertEquals(List.of("Auditório", "Sala Integração"), nomes);
	}

	@Test
	void listaUsuariosEmOrdemAlfabetica() {
		gravarUsuario("Bruno Admin", Perfil.ADMINISTRADOR);

		List<String> nomes = consulta.listarUsuarios().stream().map(Usuario::getNome).toList();

		assertEquals(List.of("Bruno Admin", "Lucas Lisboa"), nomes);
	}

	@Test
	void buscaSalaEUsuarioPeloId() {
		assertEquals("Sala Integração", consulta.buscarSala(sala.getId()).getNome());
		assertEquals("Lucas Lisboa", consulta.buscarUsuario(usuario.getId()).getNome());
	}

	@Test
	void devolveNuloQuandoOIdNaoExiste() {
		assertNull(consulta.buscarSala(999_999L));
		assertNull(consulta.buscarUsuario(999_999L));
	}
}
