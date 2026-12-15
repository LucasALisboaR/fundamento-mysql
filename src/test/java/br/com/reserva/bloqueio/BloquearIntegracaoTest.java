package br.com.reserva.bloqueio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.util.stream.Collectors;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import br.com.reserva.comum.ReservaIntegracaoBase;
import br.com.reserva.comum.excecoes.RegraNegocioException;
import br.com.reserva.reserva.Reserva;
import br.com.reserva.reserva.enums.StatusReserva;
import br.com.reserva.sala.Sala;
import br.com.reserva.usuario.Usuario;
import br.com.reserva.usuario.enums.Perfil;

class BloquearIntegracaoTest extends ReservaIntegracaoBase {

	private static final String MOTIVO = "Troca do ar-condicionado";

	private final Logger loggerDoService = Logger.getLogger(BloqueioService.class.getName());
	private final List<LogRecord> notificacoes = new CopyOnWriteArrayList<>();
	private final Handler gravador = new Handler() {
		@Override
		public void publish(LogRecord record) {
			notificacoes.add(record);
		}

		@Override
		public void flush() {
		}

		@Override
		public void close() {
		}
	};

	private Usuario admin;

	@BeforeEach
	void prepararAdminELog() {
		admin = gravarUsuario("Admin", Perfil.ADMINISTRADOR);
		loggerDoService.addHandler(gravador);
	}

	@AfterEach
	void removerGravador() {
		loggerDoService.removeHandler(gravador);
	}

	private List<Reserva> bloquearEntre10e12(Usuario quem) {
		return bloqueioService.bloquear(sala.getId(), horario("2026-12-08T10:00"), horario("2026-12-08T12:00"), MOTIVO,
				quem);
	}

	private List<Long> ids(List<Reserva> reservas) {
		return reservas.stream().map(Reserva::getId).collect(Collectors.toList());
	}

	private Reserva emUso(String inicioLocal, String fimLocal) {
		Reserva r = reserva(inicioLocal, fimLocal);
		r.setStatus(StatusReserva.EM_USO);
		r.setCheckinEm(r.getInicioUtc());
		return gravar(r);
	}

	@Test
	void cancelaNoBancoAsConfirmadasQueSeSobrepoem() {
		Reserva dentro = gravar(reserva("2026-12-08T10:30", "2026-12-08T11:30"));
		Reserva comecaAntes = gravar(reserva("2026-12-08T09:00", "2026-12-08T10:30"));
		Reserva terminaDepois = gravar(reserva("2026-12-08T11:30", "2026-12-08T13:00"));

		List<Reserva> canceladas = bloquearEntre10e12(admin);

		assertEquals(List.of(comecaAntes.getId(), dentro.getId(), terminaDepois.getId()), ids(canceladas));
		assertEquals(StatusReserva.CANCELADA, statusNoBanco(dentro.getId()));
		assertEquals(StatusReserva.CANCELADA, statusNoBanco(comecaAntes.getId()));
		assertEquals(StatusReserva.CANCELADA, statusNoBanco(terminaDepois.getId()));
		assertEquals(1L, contarBloqueios());
	}

	@Test
	void depoisDoBloqueioNaoEPossivelReservarNoPeriodo() {
		bloquearEntre10e12(admin);
		Reserva r = reserva("2026-12-08T10:00", "2026-12-08T11:00");

		RegraNegocioException e = assertThrows(RegraNegocioException.class, () -> service.reservar(r));

		assertEquals("Existe um bloqueio na sala selecionada.", e.getMessage());
	}

	@Test
	void semReservasNoPeriodoGravaOBloqueioEDevolveListaVazia() {
		List<Reserva> canceladas = bloquearEntre10e12(admin);

		assertTrue(canceladas.isEmpty());
		assertEquals(1L, contarBloqueios());
		assertTrue(notificacoes.isEmpty());
	}

	@Test
	void cancelaConfirmadaQueJaComecouSemCheckin() {
		Reserva jaComecou = gravar(reserva("2026-12-07T08:30", "2026-12-07T09:30"));

		List<Reserva> canceladas = bloqueioService.bloquear(sala.getId(), horario("2026-12-07T09:00"),
				horario("2026-12-07T10:00"), MOTIVO, admin);

		assertEquals(List.of(jaComecou.getId()), ids(canceladas));
		assertEquals(StatusReserva.CANCELADA, statusNoBanco(jaComecou.getId()));
	}

	@Test
	void ignoraReservaEmUso() {
		Reserva emUso = emUso("2026-12-07T08:30", "2026-12-07T09:30");

		List<Reserva> canceladas = bloqueioService.bloquear(sala.getId(), horario("2026-12-07T09:00"),
				horario("2026-12-07T10:00"), MOTIVO, admin);

		assertTrue(canceladas.isEmpty());
		assertEquals(StatusReserva.EM_USO, statusNoBanco(emUso.getId()));
	}

	@Test
	void naoMexeEmReservaEncostadaNemDeOutraSala() {
		Reserva antes = gravar(reserva("2026-12-08T08:00", "2026-12-08T10:00"));
		Reserva depois = gravar(reserva("2026-12-08T12:00", "2026-12-08T13:00"));
		Sala salaB = gravarSala("Sala B");
		Reserva outraSala = reserva("2026-12-08T10:00", "2026-12-08T11:00");
		outraSala.setSala(salaB);
		gravar(outraSala);

		List<Reserva> canceladas = bloquearEntre10e12(admin);

		assertTrue(canceladas.isEmpty());
		assertReservaInalterada(antes);
		assertReservaInalterada(depois);
		assertReservaInalterada(outraSala);
	}

	@Test
	void notificaODonoDeCadaReservaCancelada() {
		Usuario outroDono = gravarUsuario("Maria Souza", Perfil.COLABORADOR);
		gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));
		Reserva daMaria = reserva("2026-12-08T11:00", "2026-12-08T12:00");
		daMaria.setUsuario(outroDono);
		gravar(daMaria);

		bloquearEntre10e12(admin);

		assertEquals(2, notificacoes.size());
		assertEquals(Level.INFO, notificacoes.get(0).getLevel());
		assertEquals("Notificação para Lucas Lisboa: a reserva 'Reunião' foi cancelada por bloqueio da sala ("
				+ MOTIVO + ").", notificacoes.get(0).getMessage());
		assertEquals("Notificação para Maria Souza: a reserva 'Reunião' foi cancelada por bloqueio da sala ("
				+ MOTIVO + ").", notificacoes.get(1).getMessage());
	}

	@Test
	void aceitaBloqueioQueComecaExatamenteAgora() {
		bloqueioService.bloquear(sala.getId(), horario("2026-12-07T09:00"), horario("2026-12-07T10:00"), MOTIVO, admin);

		assertEquals(1L, contarBloqueios());
	}

	@Test
	void colaboradorNaoPodeBloquear() {
		Reserva r = gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));

		RegraNegocioException e = assertThrows(RegraNegocioException.class, () -> bloquearEntre10e12(usuario));

		assertEquals("Esta operação não é permitida.", e.getMessage());
		assertNadaMudou(r);
	}

	@Test
	void recusaFimIgualAoInicio() {
		Reserva r = gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));

		RegraNegocioException e = assertThrows(RegraNegocioException.class, () -> bloqueioService
				.bloquear(sala.getId(), horario("2026-12-08T10:00"), horario("2026-12-08T10:00"), MOTIVO, admin));

		assertEquals("O fim deve ser depois do inicio.", e.getMessage());
		assertNadaMudou(r);
	}

	@Test
	void recusaFimAntesDoInicio() {
		Reserva r = gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));

		RegraNegocioException e = assertThrows(RegraNegocioException.class, () -> bloqueioService
				.bloquear(sala.getId(), horario("2026-12-08T12:00"), horario("2026-12-08T10:00"), MOTIVO, admin));

		assertEquals("O fim deve ser depois do inicio.", e.getMessage());
		assertNadaMudou(r);
	}

	@Test
	void recusaInicioNoPassado() {
		Reserva r = gravar(reserva("2026-12-07T09:00", "2026-12-07T10:00"));

		RegraNegocioException e = assertThrows(RegraNegocioException.class, () -> bloqueioService
				.bloquear(sala.getId(), horario("2026-12-07T08:59"), horario("2026-12-07T10:00"), MOTIVO, admin));

		assertEquals("O início não pode estar no passado.", e.getMessage());
		assertNadaMudou(r);
	}

	@Test
	void recusaMotivoNulo() {
		Reserva r = gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));

		RegraNegocioException e = assertThrows(RegraNegocioException.class, () -> bloqueioService
				.bloquear(sala.getId(), horario("2026-12-08T10:00"), horario("2026-12-08T12:00"), null, admin));

		assertEquals("O motivo deve ser informado.", e.getMessage());
		assertNadaMudou(r);
	}

	@Test
	void recusaMotivoEmBranco() {
		Reserva r = gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));

		RegraNegocioException e = assertThrows(RegraNegocioException.class, () -> bloqueioService
				.bloquear(sala.getId(), horario("2026-12-08T10:00"), horario("2026-12-08T12:00"), "   ", admin));

		assertEquals("O motivo deve ser informado.", e.getMessage());
		assertNadaMudou(r);
	}

	@Test
	void recusaSalaInexistente() {
		Reserva r = gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));

		RegraNegocioException e = assertThrows(RegraNegocioException.class, () -> bloqueioService
				.bloquear(999_999L, horario("2026-12-08T10:00"), horario("2026-12-08T12:00"), MOTIVO, admin));

		assertEquals("A sala não existe.", e.getMessage());
		assertNadaMudou(r);
	}

	private void assertNadaMudou(Reserva original) {
		assertReservaInalterada(original);
		assertEquals(0L, contarBloqueios());
		assertTrue(notificacoes.isEmpty());
	}
}
