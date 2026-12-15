package br.com.reserva.serie;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import org.hibernate.Session;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import br.com.reserva.comum.ReservaIntegracaoBase;
import br.com.reserva.comum.excecoes.RegraNegocioException;
import br.com.reserva.reserva.enums.StatusReserva;
import br.com.reserva.sala.Sala;
import br.com.reserva.serie.enums.EscopoDaSerie;
import br.com.reserva.serie.enums.ModoDeCriacao;
import br.com.reserva.serie.enums.TipoRecorrencia;
import br.com.reserva.serie.records.PedidoDeSerie;
import br.com.reserva.serie.records.PreviaDaSerie;
import br.com.reserva.usuario.Usuario;
import br.com.reserva.usuario.enums.Perfil;

class EditarSerieIntegracaoTest extends ReservaIntegracaoBase {

	private static final LocalTime CATORZE = LocalTime.of(14, 0);
	private static final LocalTime QUINZE = LocalTime.of(15, 0);

	private final SerieService serieService = new SerieService(clock);

	private List<Long> ids;

	@BeforeEach
	void criarSerieTercaEQuinta() {
		PedidoDeSerie pedido = new PedidoDeSerie(sala.getId(), "Daily", 5, LocalDate.parse("2026-12-08"),
				LocalDate.parse("2026-12-18"), LocalTime.of(10, 0), LocalTime.of(11, 0), TipoRecorrencia.SEMANAL,
				Set.of(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY));
		serieService.criar(pedido, ModoDeCriacao.TUDO_OU_NADA, usuario);

		try (Session session = sessionFactory().openSession()) {
			ids = session.createQuery("select r.id from Reserva r order by r.inicioUtc", Long.class).list();
		}
	}

	private List<Instant> iniciosDaSerie() {
		return ids.stream().map(id -> reservaNoBanco(id).getInicioUtc()).toList();
	}

	private List<Instant> iniciosOriginais() {
		return List.of(horario("2026-12-08T10:00"), horario("2026-12-10T10:00"), horario("2026-12-15T10:00"),
				horario("2026-12-17T10:00"));
	}

	private void mudarStatusNoBanco(Long id, StatusReserva status) {
		try (Session session = sessionFactory().openSession()) {
			session.beginTransaction();
			session.createQuery("update Reserva r set r.status = :status where r.id = :id")
					.setParameter("status", status).setParameter("id", id).executeUpdate();
			session.getTransaction().commit();
		}
	}

	private void assertRecusa(String mensagem, Long reservaId, EscopoDaSerie escopo, Long salaId,
			LocalTime horaInicio, LocalTime horaFim, Usuario quem) {
		RegraNegocioException e = assertThrows(RegraNegocioException.class,
				() -> serieService.editar(reservaId, escopo, salaId, null, horaInicio, horaFim, quem));
		assertEquals(mensagem, e.getMessage());
		assertEquals(iniciosOriginais(), iniciosDaSerie());
	}

	@Test
	void estaESeguintesMudaOHorarioSoDaEscolhidaEmDiante() {
		PreviaDaSerie resultado = serieService.editar(ids.get(1), EscopoDaSerie.ESTA_E_SEGUINTES, sala.getId(),
				null, CATORZE, QUINZE, usuario);

		assertTrue(resultado.conflitantes().isEmpty());
		assertEquals(List.of(horario("2026-12-08T10:00"), horario("2026-12-10T14:00"), horario("2026-12-15T14:00"),
				horario("2026-12-17T14:00")), iniciosDaSerie());
		assertEquals(horario("2026-12-10T15:00"), reservaNoBanco(ids.get(1)).getFimUtc());
	}

	@Test
	void soEstaMudaApenasOTituloDaEscolhida() {
		serieService.editar(ids.get(2), EscopoDaSerie.SO_ESTA, sala.getId(), "Retro", null, null, usuario);

		assertEquals(List.of("Daily", "Daily", "Retro", "Daily"),
				ids.stream().map(id -> reservaNoBanco(id).getTitulo()).toList());
		assertEquals(iniciosOriginais(), iniciosDaSerie());
	}

	@Test
	void conflitoEmUmaOcorrenciaNaoMudaNenhuma() {
		gravar(reserva("2026-12-15T14:00", "2026-12-15T15:00"));

		PreviaDaSerie resultado = serieService.editar(ids.get(0), EscopoDaSerie.TODAS, sala.getId(), null, CATORZE,
				QUINZE, usuario);

		assertEquals(3, resultado.livres().size());
		assertEquals(1, resultado.conflitantes().size());
		assertEquals(horario("2026-12-15T14:00"), resultado.conflitantes().get(0).ocorrencia().inicio());
		assertEquals("Já existe reserva neste horário.", resultado.conflitantes().get(0).motivo());
		assertEquals(iniciosOriginais(), iniciosDaSerie());
	}

	@Test
	void todasTrocaASalaDaSerieInteira() {
		Sala salaB = gravarSala("Sala B");

		serieService.editar(ids.get(0), EscopoDaSerie.TODAS, salaB.getId(), null, null, null, usuario);

		assertEquals(List.of(salaB.getId(), salaB.getId(), salaB.getId(), salaB.getId()),
				ids.stream().map(this::salaIdNoBanco).toList());
		assertEquals(iniciosOriginais(), iniciosDaSerie());
	}

	@Test
	void trocaDeSalaSoComTodas() {
		Sala salaB = gravarSala("Sala B");

		assertRecusa("Para trocar de sala, a alteração deve valer para todas as reservas da série.", ids.get(1),
				EscopoDaSerie.SO_ESTA, salaB.getId(), null, null, usuario);
		assertEquals(sala.getId(), salaIdNoBanco(ids.get(1)));
	}

	@Test
	void horarioInvertidoRecusaSemMudarNada() {
		assertRecusa("O horário final deve ser depois do horário inicial.", ids.get(0), EscopoDaSerie.TODAS,
				sala.getId(), QUINZE, CATORZE, usuario);
	}

	@Test
	void escolhidaEmUsoNaoPodeSerEditada() {
		mudarStatusNoBanco(ids.get(0), StatusReserva.EM_USO);

		assertRecusa("A alteração só é permitida antes do início da reserva.", ids.get(0),
				EscopoDaSerie.ESTA_E_SEGUINTES, sala.getId(), CATORZE, QUINZE, usuario);
	}

	@Test
	void nemOAdministradorEditaSerieDeOutro() {
		assertRecusa("Esta operação não é permitida.", ids.get(0), EscopoDaSerie.TODAS, sala.getId(), CATORZE,
				QUINZE, gravarUsuario("Admin", Perfil.ADMINISTRADOR));
	}

	@Test
	void salaObrigatoria() {
		assertRecusa("A sala é obrigatória.", ids.get(0), EscopoDaSerie.TODAS, null, CATORZE, QUINZE, usuario);
	}
}
