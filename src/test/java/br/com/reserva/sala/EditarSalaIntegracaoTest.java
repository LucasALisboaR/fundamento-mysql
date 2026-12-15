package br.com.reserva.sala;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.List;

import org.hibernate.Session;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import br.com.reserva.comum.ReservaIntegracaoBase;
import br.com.reserva.comum.excecoes.RegraNegocioException;
import br.com.reserva.reserva.Reserva;
import br.com.reserva.reserva.enums.StatusReserva;
import br.com.reserva.usuario.Usuario;
import br.com.reserva.usuario.enums.Perfil;

class EditarSalaIntegracaoTest extends ReservaIntegracaoBase {

	private static final String RESERVA_IMPEDE = "A alteração deixaria 1 reserva(s) futura(s) fora das regras da sala.";
	private static final List<DayOfWeek> SEG_A_SEX = List.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY,
			DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY);

	private final SalaService salaService = new SalaService(clock);

	private Usuario admin;

	@BeforeEach
	void criarAdmin() {
		admin = gravarUsuario("Admin", Perfil.ADMINISTRADOR);
	}

	private Sala salaNoBanco() {
		try (Session session = sessionFactory().openSession()) {
			return session.find(Sala.class, sala.getId());
		}
	}

	private void assertRecusa(String mensagem, Executable acao) {
		RegraNegocioException e = assertThrows(RegraNegocioException.class, acao);
		assertEquals(mensagem, e.getMessage());
	}

	private void assertSalaInalterada() {
		Sala noBanco = salaNoBanco();
		assertEquals("Sala Integração", noBanco.getNome());
		assertEquals(10, noBanco.getCapacidade());
		assertEquals(SP, noBanco.getFuso());
		assertEquals(LocalTime.of(7, 0), noBanco.getAbertura());
		assertEquals(LocalTime.of(22, 0), noBanco.getFechamento());
		assertEquals(EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY), noBanco.getDiasFuncionamento());
	}

	private Sala editar(Integer capacidade, ZoneId fuso, LocalTime abertura, LocalTime fechamento,
			List<DayOfWeek> dias) {
		return salaService.editar(null, capacidade, null, fuso, abertura, fechamento, dias, sala.getId(), admin);
	}

	private Reserva reservaCom(String inicio, String fim, int participantes, StatusReserva status) {
		return gravar(new Reserva("Reunião", horario(inicio), horario(fim), participantes, status, null, sala, usuario,
				null));
	}

	@Test
	void edicaoValidaGravaOsNovosValores() {
		salaService.editar("Sala Nova", 20, null, ZoneId.of("America/Manaus"), LocalTime.of(8, 0),
				LocalTime.of(18, 0), List.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY), sala.getId(), admin);

		Sala noBanco = salaNoBanco();
		assertEquals("Sala Nova", noBanco.getNome());
		assertEquals(20, noBanco.getCapacidade());
		assertEquals(ZoneId.of("America/Manaus"), noBanco.getFuso());
		assertEquals(LocalTime.of(8, 0), noBanco.getAbertura());
		assertEquals(LocalTime.of(18, 0), noBanco.getFechamento());
		assertEquals(EnumSet.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY), noBanco.getDiasFuncionamento());
	}

	@Test
	void camposNaoInformadosContinuamComoEstavam() {
		editar(12, null, null, null, null);

		Sala noBanco = salaNoBanco();
		assertEquals(12, noBanco.getCapacidade());
		assertEquals(LocalTime.of(7, 0), noBanco.getAbertura());
		assertEquals(LocalTime.of(22, 0), noBanco.getFechamento());
		assertEquals(EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY), noBanco.getDiasFuncionamento());
	}

	@Test
	void capacidadeAbaixoDeReservaFuturaRecusa() {
		reservaCom("2026-12-08T10:00", "2026-12-08T11:00", 5, StatusReserva.CONFIRMADA);

		assertRecusa(RESERVA_IMPEDE, () -> editar(4, null, null, null, null));

		assertSalaInalterada();
	}

	@Test
	void capacidadeIgualAosParticipantesAceita() {
		reservaCom("2026-12-08T10:00", "2026-12-08T11:00", 5, StatusReserva.CONFIRMADA);

		editar(5, null, null, null, null);

		assertEquals(5, salaNoBanco().getCapacidade());
	}

	@Test
	void reservaPassadaNaoImpede() {
		reservaCom("2026-12-04T10:00", "2026-12-04T11:00", 5, StatusReserva.CONCLUIDA);

		editar(4, null, null, null, null);

		assertEquals(4, salaNoBanco().getCapacidade());
	}

	@Test
	void reservaConfirmadaQueJaPassouNaoImpede() {
		reservaCom("2026-12-04T10:00", "2026-12-04T11:00", 5, StatusReserva.CONFIRMADA);

		editar(4, null, null, null, null);

		assertEquals(4, salaNoBanco().getCapacidade());
	}

	@Test
	void reservaFuturaCanceladaNaoImpede() {
		reservaCom("2026-12-08T10:00", "2026-12-08T11:00", 5, StatusReserva.CANCELADA);

		editar(4, null, null, null, null);

		assertEquals(4, salaNoBanco().getCapacidade());
	}

	@Test
	void aberturaDepoisDoInicioDeReservaFuturaRecusa() {
		reservaCom("2026-12-08T07:30", "2026-12-08T08:30", 5, StatusReserva.CONFIRMADA);

		assertRecusa(RESERVA_IMPEDE, () -> editar(null, null, LocalTime.of(8, 0), null, null));

		assertSalaInalterada();
	}

	@Test
	void reservaQueComecaNaNovaAberturaAceita() {
		reservaCom("2026-12-08T08:00", "2026-12-08T09:00", 5, StatusReserva.CONFIRMADA);

		editar(null, null, LocalTime.of(8, 0), null, null);

		assertEquals(LocalTime.of(8, 0), salaNoBanco().getAbertura());
	}

	@Test
	void fechamentoAntesDoFimDeReservaFuturaRecusa() {
		reservaCom("2026-12-08T17:30", "2026-12-08T18:30", 5, StatusReserva.CONFIRMADA);

		assertRecusa(RESERVA_IMPEDE, () -> editar(null, null, null, LocalTime.of(18, 0), null));

		assertSalaInalterada();
	}

	@Test
	void reservaQueTerminaNoNovoFechamentoAceita() {
		reservaCom("2026-12-08T17:00", "2026-12-08T18:00", 5, StatusReserva.CONFIRMADA);

		editar(null, null, null, LocalTime.of(18, 0), null);

		assertEquals(LocalTime.of(18, 0), salaNoBanco().getFechamento());
	}

	@Test
	void tirarDiaComReservaFuturaRecusa() {
		reservaCom("2026-12-08T10:00", "2026-12-08T11:00", 5, StatusReserva.CONFIRMADA);

		assertRecusa(RESERVA_IMPEDE, () -> editar(null, null, null, null,
				List.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY)));

		assertSalaInalterada();
	}

	@Test
	void trocarFusoComReservaFuturaRecusa() {
		reservaCom("2026-12-08T10:00", "2026-12-08T11:00", 5, StatusReserva.CONFIRMADA);

		assertRecusa("Não é possível trocar o fuso de uma sala com reservas futuras.",
				() -> editar(null, ZoneId.of("America/Manaus"), null, null, null));

		assertSalaInalterada();
	}

	@Test
	void informarOMesmoFusoComReservaFuturaAceita() {
		reservaCom("2026-12-08T10:00", "2026-12-08T11:00", 5, StatusReserva.CONFIRMADA);

		editar(12, SP, null, null, null);

		assertEquals(12, salaNoBanco().getCapacidade());
	}

	@Test
	void fechamentoAntesDaAberturaRecusa() {
		assertRecusa("A hora de fechamento da sala deve ser posterior que a hora de abertura.",
				() -> editar(null, null, LocalTime.of(23, 0), null, null));

		assertSalaInalterada();
	}

	@Test
	void capacidadeZeroRecusa() {
		assertRecusa("A capacidade da sala deve ser de pelo menos 1.", () -> editar(0, null, null, null, null));

		assertSalaInalterada();
	}

	@Test
	void semDiasDeFuncionamentoRecusa() {
		assertRecusa("A sala deve ter seus dias de funcionamento informados.",
				() -> editar(null, null, null, null, List.of()));

		assertSalaInalterada();
	}

	@Test
	void colaboradorNaoEdita() {
		assertRecusa("Esta operação não é permitida.", () -> salaService.editar(null, 20, null, null, null, null,
				SEG_A_SEX, sala.getId(), usuario));

		assertSalaInalterada();
	}

	@Test
	void salaInexistenteRecusa() {
		assertRecusa("A sala não existe",
				() -> salaService.editar(null, 20, null, null, null, null, SEG_A_SEX, 999_999L, admin));
	}
}
