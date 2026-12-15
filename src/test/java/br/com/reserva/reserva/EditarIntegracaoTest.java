package br.com.reserva.reserva;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.time.LocalTime;

import org.hibernate.Session;
import org.junit.jupiter.api.Test;

import br.com.reserva.comum.ReservaIntegracaoBase;
import br.com.reserva.comum.excecoes.RegraNegocioException;
import br.com.reserva.reserva.enums.StatusReserva;
import br.com.reserva.sala.Sala;
import br.com.reserva.serie.SerieService;
import br.com.reserva.serie.enums.ModoDeCriacao;
import br.com.reserva.serie.enums.TipoRecorrencia;
import br.com.reserva.serie.records.PedidoDeSerie;
import br.com.reserva.usuario.Usuario;
import br.com.reserva.usuario.enums.Perfil;

class EditarIntegracaoTest extends ReservaIntegracaoBase {

	@Test
	void donoEditaHorarioNaMesmaSala() {
		Reserva r = gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));

		service.editar(r.getId(), sala.getId(), null,
				horario("2026-12-08T14:00"), horario("2026-12-08T15:00"), usuario);

		Reserva noBanco = reservaNoBanco(r.getId());
		assertEquals(horario("2026-12-08T14:00"), noBanco.getInicioUtc());
		assertEquals(horario("2026-12-08T15:00"), noBanco.getFimUtc());
		assertEquals(StatusReserva.CONFIRMADA, noBanco.getStatus());
		assertNull(noBanco.getCheckinEm());
	}

	@Test
	void donoEditaSoOTitulo() {
		Reserva r = gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));

		service.editar(r.getId(), sala.getId(), "Planejamento", null, null, usuario);

		Reserva noBanco = reservaNoBanco(r.getId());
		assertEquals("Planejamento", noBanco.getTitulo());
		assertEquals(r.getInicioUtc(), noBanco.getInicioUtc());
		assertEquals(r.getFimUtc(), noBanco.getFimUtc());
	}

	@Test
	void tituloEmBrancoNaoAlteraOTitulo() {
		Reserva r = gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));

		service.editar(r.getId(), sala.getId(), "   ", null, null, usuario);

		assertEquals("Reunião", reservaNoBanco(r.getId()).getTitulo());
	}

	@Test
	void donoMudaParaOutraSalaLivre() {
		Reserva r = gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));
		Sala salaB = gravarSala("Sala B");

		service.editar(r.getId(), salaB.getId(), null, null, null, usuario);

		assertEquals(salaB.getId(), salaIdNoBanco(r.getId()));
	}

	@Test
	void naoMudaParaOutraSalaOcupadaNoHorario() {
		Reserva r = gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));
		Sala salaB = gravarSala("Sala B");
		Reserva ocupaB = reserva("2026-12-08T10:00", "2026-12-08T11:00");
		ocupaB.setSala(salaB);
		gravar(ocupaB);

		RegraNegocioException e = assertThrows(RegraNegocioException.class, () ->
		service.editar(r.getId(), salaB.getId(), null, null, null, usuario));

		assertEquals("Não foi possível reservar, houve um conflito.", e.getMessage());
		assertReservaInalterada(r);
	}

	@Test
	void naoEditaParaHorarioQueConflitaNaMesmaSala() {
		gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));
		Reserva r = gravar(reserva("2026-12-08T14:00", "2026-12-08T15:00"));

		RegraNegocioException e = assertThrows(RegraNegocioException.class, () ->
		service.editar(r.getId(), sala.getId(), null,
				horario("2026-12-08T10:30"), horario("2026-12-08T11:30"), usuario));

		assertEquals("Não foi possível reservar, houve um conflito.", e.getMessage());
		assertReservaInalterada(r);
	}

	@Test
	void moverSobrepondoElaMesmaNaoEhConflito() {
		Reserva r = gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));

		assertDoesNotThrow(() -> service.editar(r.getId(), sala.getId(), null,
				horario("2026-12-08T10:30"), horario("2026-12-08T11:30"), usuario));

		assertEquals(horario("2026-12-08T10:30"), reservaNoBanco(r.getId()).getInicioUtc());
	}

	@Test
	void outroUsuarioMesmoAdmNaoEdita() {
		Reserva r = gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));
		Usuario u2 = gravarUsuario("Tester", Perfil.ADMINISTRADOR);

		RegraNegocioException e = assertThrows(RegraNegocioException.class, () ->
		service.editar(r.getId(), sala.getId(), "Invasão", null, null, u2));

		assertEquals("Esta operação não é permitida.", e.getMessage());
		assertReservaInalterada(r);
	}

	@Test
	void naoEditaReservaQueJaComecou() {
		Reserva r = gravar(reserva("2026-12-07T08:00", "2026-12-07T09:30"));

		RegraNegocioException e = assertThrows(RegraNegocioException.class, () ->
		service.editar(r.getId(), sala.getId(), "Atrasada", null, null, usuario));

		assertEquals("A alteração só é permitida antes do início da reserva.", e.getMessage());
		assertReservaInalterada(r);
	}

	@Test
	void naoEditaExatamenteNoInicio() {
		Reserva r = gravar(reserva("2026-12-07T09:00", "2026-12-07T10:00"));

		RegraNegocioException e = assertThrows(RegraNegocioException.class, () ->
		service.editar(r.getId(), sala.getId(), "No limite", null, null, usuario));

		assertEquals("A alteração só é permitida antes do início da reserva.", e.getMessage());
		assertReservaInalterada(r);
	}

	@Test
	void naoEditaReservaCancelada() {
		Reserva r = reserva("2026-12-08T10:00", "2026-12-08T11:00");
		r.setStatus(StatusReserva.CANCELADA);
		gravar(r);

		RegraNegocioException e = assertThrows(RegraNegocioException.class, () ->
		service.editar(r.getId(), sala.getId(), "Ressuscitar", null, null, usuario));

		assertEquals("A alteração só é permitida antes do início da reserva.", e.getMessage());
		assertReservaInalterada(r);
	}

	@Test
	void novoHorarioInvalidoNaoAlteraNada() {
		Reserva r = gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));

		RegraNegocioException e = assertThrows(RegraNegocioException.class, () ->
		service.editar(r.getId(), sala.getId(), "Longa demais",
				horario("2026-12-08T10:00"), horario("2026-12-08T15:00"), usuario));

		assertEquals("A duração deve ser de no mínimo 15 minutos e no máximo 4 horas.", e.getMessage());
		assertReservaInalterada(r);
	}

	@Test
	void salaEhObrigatoria() {
		Reserva r = gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));

		RegraNegocioException e = assertThrows(RegraNegocioException.class, () ->
		service.editar(r.getId(), null, "Sem sala", null, null, usuario));

		assertEquals("A sala é obrigatório.", e.getMessage());
		assertReservaInalterada(r);
	}

	@Test
	void naoEditaParaSalaInexistente() {
		Reserva r = gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));

		RegraNegocioException e = assertThrows(RegraNegocioException.class, () ->
		service.editar(r.getId(), 999999L, null, null, null, usuario));

		assertEquals("A sala não existe.", e.getMessage());
		assertReservaInalterada(r);
	}

	@Test
	void naoEditaReservaInexistente() {
		RegraNegocioException e = assertThrows(RegraNegocioException.class, () ->
		service.editar(999999L, sala.getId(), null, null, null, usuario));

		assertEquals("A reserva não existe.", e.getMessage());
	}

	@Test
	void reservaDeSerieNaoTrocaDeSalaSozinha() {
		new SerieService(clock).criar(new PedidoDeSerie(sala.getId(), "Daily", 5, LocalDate.parse("2026-12-08"),
				LocalDate.parse("2026-12-08"), LocalTime.of(10, 0), LocalTime.of(11, 0), TipoRecorrencia.DIARIA, null),
				ModoDeCriacao.TUDO_OU_NADA, usuario);
		Long id;
		try (Session session = sessionFactory().openSession()) {
			id = session.createQuery("select r.id from Reserva r", Long.class).getSingleResult();
		}
		Sala salaB = gravarSala("Sala B");

		RegraNegocioException e = assertThrows(RegraNegocioException.class,
				() -> service.editar(id, salaB.getId(), null, null, null, usuario));

		assertEquals("Para trocar de sala, a alteração deve valer para todas as reservas da série.", e.getMessage());
		assertEquals(sala.getId(), salaIdNoBanco(id));
	}
}
