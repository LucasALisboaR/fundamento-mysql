package br.com.reserva.minhasreservas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import org.hibernate.Session;
import org.junit.jupiter.api.Test;

import br.com.reserva.comum.RegraNegocioException;
import br.com.reserva.comum.ReservaIntegracaoBase;
import br.com.reserva.reserva.Reserva;
import br.com.reserva.serie.EscopoDaSerie;
import br.com.reserva.serie.ModoDeCriacao;
import br.com.reserva.serie.PedidoDeSerie;
import br.com.reserva.serie.SerieService;
import br.com.reserva.serie.TipoRecorrencia;
import br.com.reserva.usuario.Perfil;
import br.com.reserva.usuario.Usuario;

/*
 * MinhasReservasService decide se a alteração vai para a reserva avulsa
 * (ReservaService) ou para a série (SerieService) e devolve um resultado
 * fechado: Alterada ou ComConflito. As regras em si têm os próprios testes.
 */
class AlterarMinhaReservaIntegracaoTest extends ReservaIntegracaoBase {

	private static final LocalTime DEZ = LocalTime.of(10, 0);
	private static final LocalTime ONZE = LocalTime.of(11, 0);
	private static final LocalTime CATORZE = LocalTime.of(14, 0);
	private static final LocalTime QUINZE = LocalTime.of(15, 0);

	private final MinhasReservasService minhasReservas = new MinhasReservasService(clock);

	private List<Long> criarSerieTercaEQuinta() {
		new SerieService(clock).criar(new PedidoDeSerie(sala.getId(), "Daily", 5, LocalDate.parse("2026-12-08"),
				LocalDate.parse("2026-12-11"), DEZ, ONZE, TipoRecorrencia.SEMANAL,
				Set.of(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY)), ModoDeCriacao.TUDO_OU_NADA, usuario);
		try (Session session = sessionFactory().openSession()) {
			return session.createQuery("select r.id from Reserva r order by r.inicioUtc", Long.class).list();
		}
	}

	@Test
	void buscarAlteravelSoAchaReservaPropriaQueAindaNaoComecou() {
		Reserva futura = gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));
		Reserva comecou = gravar(reserva("2026-12-07T08:45", "2026-12-07T09:45"));
		Usuario outro = gravarUsuario("Outra Pessoa", Perfil.COLABORADOR);

		assertEquals(futura.getId(), minhasReservas.buscarAlteravel(usuario, futura.getId()).orElseThrow().getId());
		assertTrue(minhasReservas.buscarAlteravel(usuario, comecou.getId()).isEmpty());
		assertTrue(minhasReservas.buscarAlteravel(outro, futura.getId()).isEmpty());
	}

	@Test
	void reservaAvulsaMudaODiaEAHoraNoFusoDaSala() {
		Reserva r = gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));

		ResultadoDaAlteracao resultado = minhasReservas.alterar(new AlteracaoDeReserva(r.getId(), sala.getId(),
				"Novo título", LocalDate.parse("2026-12-09"), CATORZE, QUINZE, null), usuario);

		assertEquals(new ResultadoDaAlteracao.Alterada(1), resultado);
		Reserva noBanco = reservaNoBanco(r.getId());
		assertEquals("Novo título", noBanco.getTitulo());
		assertEquals(horario("2026-12-09T14:00"), noBanco.getInicioUtc());
		assertEquals(horario("2026-12-09T15:00"), noBanco.getFimUtc());
	}

	@Test
	void reservaAvulsaSemDiaERecusada() {
		Reserva r = gravar(reserva("2026-12-08T10:00", "2026-12-08T11:00"));

		RegraNegocioException e = assertThrows(RegraNegocioException.class, () -> minhasReservas
				.alterar(new AlteracaoDeReserva(r.getId(), sala.getId(), null, null, CATORZE, QUINZE, null), usuario));

		assertEquals("Informe o dia.", e.getMessage());
		assertReservaInalterada(r);
	}

	@Test
	void serieAlteradaDevolveQuantasMudaram() {
		List<Long> ids = criarSerieTercaEQuinta();

		ResultadoDaAlteracao resultado = minhasReservas.alterar(new AlteracaoDeReserva(ids.get(0), sala.getId(),
				null, null, CATORZE, QUINZE, EscopoDaSerie.TODAS), usuario);

		assertEquals(new ResultadoDaAlteracao.Alterada(2), resultado);
		assertEquals(horario("2026-12-10T14:00"), reservaNoBanco(ids.get(1)).getInicioUtc());
	}

	@Test
	void serieComConflitoNaoGravaNadaEDevolveAsConflitantes() {
		List<Long> ids = criarSerieTercaEQuinta();
		Usuario outro = gravarUsuario("Outra Pessoa", Perfil.COLABORADOR);
		Reserva ocupando = reserva("2026-12-10T14:00", "2026-12-10T15:00");
		ocupando.setUsuario(outro);
		gravar(ocupando);

		ResultadoDaAlteracao resultado = minhasReservas.alterar(new AlteracaoDeReserva(ids.get(0), sala.getId(),
				null, null, CATORZE, QUINZE, EscopoDaSerie.TODAS), usuario);

		ResultadoDaAlteracao.ComConflito conflito = assertInstanceOf(ResultadoDaAlteracao.ComConflito.class,
				resultado);
		assertEquals(sala.getId(), conflito.sala().getId());
		assertEquals(1, conflito.conflitantes().size());
		assertEquals(horario("2026-12-10T14:00"), conflito.conflitantes().get(0).ocorrencia().inicio());
		assertEquals(horario("2026-12-08T10:00"), reservaNoBanco(ids.get(0)).getInicioUtc());
	}

	@Test
	void reservaQueNaoPodeMaisSerAlteradaERecusada() {
		Reserva comecou = gravar(reserva("2026-12-07T08:45", "2026-12-07T09:45"));

		RegraNegocioException e = assertThrows(RegraNegocioException.class,
				() -> minhasReservas.alterar(new AlteracaoDeReserva(comecou.getId(), sala.getId(), null,
						LocalDate.parse("2026-12-08"), CATORZE, QUINZE, null), usuario));

		assertEquals("Esta reserva não pode mais ser alterada.", e.getMessage());
		assertReservaInalterada(comecou);
	}
}
