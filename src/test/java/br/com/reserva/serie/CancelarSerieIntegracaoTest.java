package br.com.reserva.serie;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import org.hibernate.Session;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import br.com.reserva.comum.ReservaIntegracaoBase;
import br.com.reserva.comum.excecoes.RegraNegocioException;
import br.com.reserva.reserva.Reserva;
import br.com.reserva.reserva.enums.StatusReserva;
import br.com.reserva.serie.enums.EscopoDaSerie;
import br.com.reserva.serie.enums.ModoDeCriacao;
import br.com.reserva.serie.enums.TipoRecorrencia;
import br.com.reserva.serie.records.PedidoDeSerie;
import br.com.reserva.usuario.Usuario;
import br.com.reserva.usuario.enums.Perfil;

class CancelarSerieIntegracaoTest extends ReservaIntegracaoBase {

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

	private List<StatusReserva> statusDaSerie() {
		return ids.stream().map(this::statusNoBanco).toList();
	}

	private void mudarStatusNoBanco(Long id, StatusReserva status) {
		try (Session session = sessionFactory().openSession()) {
			session.beginTransaction();
			session.createQuery("update Reserva r set r.status = :status where r.id = :id")
					.setParameter("status", status).setParameter("id", id).executeUpdate();
			session.getTransaction().commit();
		}
	}

	private void assertRecusa(String mensagem, Long reservaId, EscopoDaSerie escopo, Usuario quem) {
		RegraNegocioException e = assertThrows(RegraNegocioException.class,
				() -> serieService.cancelar(reservaId, escopo, quem));
		assertEquals(mensagem, e.getMessage());
	}

	@Test
	void soEstaCancelaApenasAEscolhida() {
		serieService.cancelar(ids.get(1), EscopoDaSerie.SO_ESTA, usuario);

		assertEquals(List.of(StatusReserva.CONFIRMADA, StatusReserva.CANCELADA, StatusReserva.CONFIRMADA,
				StatusReserva.CONFIRMADA), statusDaSerie());
	}

	@Test
	void estaESeguintesNaoMexeNasAnteriores() {
		List<Reserva> canceladas = serieService.cancelar(ids.get(1), EscopoDaSerie.ESTA_E_SEGUINTES, usuario);

		assertEquals(3, canceladas.size());
		assertEquals(List.of(StatusReserva.CONFIRMADA, StatusReserva.CANCELADA, StatusReserva.CANCELADA,
				StatusReserva.CANCELADA), statusDaSerie());
	}

	@Test
	void todasPreservaOcorrenciaEmUso() {
		mudarStatusNoBanco(ids.get(0), StatusReserva.EM_USO);

		List<Reserva> canceladas = serieService.cancelar(ids.get(2), EscopoDaSerie.TODAS, usuario);

		assertEquals(3, canceladas.size());
		assertEquals(List.of(StatusReserva.EM_USO, StatusReserva.CANCELADA, StatusReserva.CANCELADA,
				StatusReserva.CANCELADA), statusDaSerie());
	}

	@Test
	void administradorCancelaSerieDeOutroUsuario() {
		serieService.cancelar(ids.get(0), EscopoDaSerie.TODAS, gravarUsuario("Admin", Perfil.ADMINISTRADOR));

		assertEquals(List.of(StatusReserva.CANCELADA, StatusReserva.CANCELADA, StatusReserva.CANCELADA,
				StatusReserva.CANCELADA), statusDaSerie());
	}

	@Test
	void escolhidaQueNaoPodeSerCanceladaNaoMudaNada() {
		mudarStatusNoBanco(ids.get(0), StatusReserva.EM_USO);

		assertRecusa("A reserva não pode ser cancelada.", ids.get(0), EscopoDaSerie.ESTA_E_SEGUINTES, usuario);

		assertEquals(List.of(StatusReserva.EM_USO, StatusReserva.CONFIRMADA, StatusReserva.CONFIRMADA,
				StatusReserva.CONFIRMADA), statusDaSerie());
	}

	@Test
	void outroColaboradorNaoPodeCancelar() {
		assertRecusa("Esta operação não é permitida.", ids.get(0), EscopoDaSerie.TODAS,
				gravarUsuario("Outro", Perfil.COLABORADOR));

		assertEquals(List.of(StatusReserva.CONFIRMADA, StatusReserva.CONFIRMADA, StatusReserva.CONFIRMADA,
				StatusReserva.CONFIRMADA), statusDaSerie());
	}

	@Test
	void reservaSemSerieRecusaEscopoDeSerie() {
		Reserva avulsa = gravar(reserva("2026-12-09T10:00", "2026-12-09T11:00"));

		assertRecusa("A reserva não faz parte de uma série.", avulsa.getId(), EscopoDaSerie.TODAS, usuario);

		assertEquals(StatusReserva.CONFIRMADA, statusNoBanco(avulsa.getId()));
	}

	@Test
	void reservaInexistente() {
		assertRecusa("A reserva não existe.", 999L, EscopoDaSerie.TODAS, usuario);
	}
}
