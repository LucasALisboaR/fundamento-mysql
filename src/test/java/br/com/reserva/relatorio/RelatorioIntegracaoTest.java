package br.com.reserva.relatorio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import br.com.reserva.comum.ReservaIntegracaoBase;
import br.com.reserva.comum.excecoes.RegraNegocioException;
import br.com.reserva.reserva.Reserva;
import br.com.reserva.reserva.enums.StatusReserva;
import br.com.reserva.sala.Sala;
import br.com.reserva.usuario.Usuario;
import br.com.reserva.usuario.enums.Perfil;

class RelatorioIntegracaoTest extends ReservaIntegracaoBase {

	private static final LocalDate PRIMEIRO_DE_DEZEMBRO = LocalDate.of(2026, 12, 1);
	private static final LocalDate TRES_DE_DEZEMBRO = LocalDate.of(2026, 12, 3);

	private final RelatorioService relatorioService = new RelatorioService();

	private Usuario admin;

	@BeforeEach
	void prepararAdmin() {
		admin = gravarUsuario("Admin", Perfil.ADMINISTRADOR);
	}

	private Reserva gravarComStatus(StatusReserva status, String inicioLocal, String fimLocal) {
		Reserva r = reserva(inicioLocal, fimLocal);
		r.setStatus(status);
		return gravar(r);
	}

	private ResumoDaSala resumoDa(List<ResumoDaSala> resumos, Sala s) {
		return resumos.stream().filter(r -> r.sala().getId().equals(s.getId())).findFirst().orElseThrow();
	}

	@Test
	void colaboradorNaoVeRelatorio() {
		RegraNegocioException e = assertThrows(RegraNegocioException.class,
				() -> relatorioService.resumirSalas(PRIMEIRO_DE_DEZEMBRO, TRES_DE_DEZEMBRO, usuario));
		assertEquals("Apenas administradores podem ver relatórios.", e.getMessage());
	}

	@Test
	void periodoEhObrigatorio() {
		RegraNegocioException e = assertThrows(RegraNegocioException.class,
				() -> relatorioService.resumirSalas(null, TRES_DE_DEZEMBRO, admin));
		assertEquals("Informe o período.", e.getMessage());
	}

	@Test
	void dataFinalNaoPodeSerAntesDaInicial() {
		RegraNegocioException e = assertThrows(RegraNegocioException.class,
				() -> relatorioService.resumirSalas(TRES_DE_DEZEMBRO, PRIMEIRO_DE_DEZEMBRO, admin));
		assertEquals("A data final deve ser igual ou posterior à inicial.", e.getMessage());
	}

	@Test
	void contaReservasPorStatusECalculaATaxaDeNaoComparecimento() {
		gravarComStatus(StatusReserva.CONCLUIDA, "2026-12-01T09:00", "2026-12-01T10:00");
		gravarComStatus(StatusReserva.CONCLUIDA, "2026-12-01T10:00", "2026-12-01T11:00");
		gravarComStatus(StatusReserva.EM_USO, "2026-12-02T09:00", "2026-12-02T10:00");
		gravarComStatus(StatusReserva.NAO_COMPARECEU, "2026-12-02T10:00", "2026-12-02T11:00");
		gravarComStatus(StatusReserva.CANCELADA, "2026-12-03T09:00", "2026-12-03T10:00");
		gravarComStatus(StatusReserva.CONFIRMADA, "2026-12-03T10:00", "2026-12-03T11:00");

		ResumoDaSala resumo = resumoDa(relatorioService.resumirSalas(PRIMEIRO_DE_DEZEMBRO, TRES_DE_DEZEMBRO, admin), sala);

		assertEquals(2, resumo.quantidade(StatusReserva.CONCLUIDA));
		assertEquals(1, resumo.quantidade(StatusReserva.EM_USO));
		assertEquals(1, resumo.quantidade(StatusReserva.NAO_COMPARECEU));
		assertEquals(1, resumo.quantidade(StatusReserva.CANCELADA));
		assertEquals(1, resumo.quantidade(StatusReserva.CONFIRMADA));
		assertEquals(6, resumo.total());
		assertEquals(25, resumo.taxaDeNaoComparecimento());
	}

	@Test
	void taxaEhArredondada() {
		gravarComStatus(StatusReserva.NAO_COMPARECEU, "2026-12-01T09:00", "2026-12-01T10:00");
		gravarComStatus(StatusReserva.CONCLUIDA, "2026-12-01T10:00", "2026-12-01T11:00");
		gravarComStatus(StatusReserva.CONCLUIDA, "2026-12-01T11:00", "2026-12-01T12:00");

		ResumoDaSala resumo = resumoDa(relatorioService.resumirSalas(PRIMEIRO_DE_DEZEMBRO, TRES_DE_DEZEMBRO, admin), sala);

		assertEquals(33, resumo.taxaDeNaoComparecimento());
	}

	@Test
	void canceladasEConfirmadasNaoEntramNaTaxa() {
		gravarComStatus(StatusReserva.CANCELADA, "2026-12-01T09:00", "2026-12-01T10:00");
		gravarComStatus(StatusReserva.CONFIRMADA, "2026-12-01T10:00", "2026-12-01T11:00");

		ResumoDaSala resumo = resumoDa(relatorioService.resumirSalas(PRIMEIRO_DE_DEZEMBRO, TRES_DE_DEZEMBRO, admin), sala);

		assertEquals(2, resumo.total());
		assertNull(resumo.taxaDeNaoComparecimento());
	}

	@Test
	void periodoIncluiODiaFinalInteiroNoFusoDaSala() {
		gravarComStatus(StatusReserva.CONCLUIDA, "2026-11-30T21:00", "2026-11-30T21:30");
		gravarComStatus(StatusReserva.CONCLUIDA, "2026-12-01T07:00", "2026-12-01T08:00");
		gravarComStatus(StatusReserva.CONCLUIDA, "2026-12-03T21:30", "2026-12-03T22:00");
		gravarComStatus(StatusReserva.CONCLUIDA, "2026-12-04T07:00", "2026-12-04T08:00");

		ResumoDaSala resumo = resumoDa(relatorioService.resumirSalas(PRIMEIRO_DE_DEZEMBRO, TRES_DE_DEZEMBRO, admin), sala);

		assertEquals(2, resumo.total());
	}

	@Test
	void cadaSalaContaSoAsProprias() {
		Sala auditorio = gravarSala("Auditório");
		gravarComStatus(StatusReserva.CONCLUIDA, "2026-12-01T09:00", "2026-12-01T10:00");
		gravar(new Reserva("Palestra", horario("2026-12-01T09:00"), horario("2026-12-01T10:00"), 5,
				StatusReserva.NAO_COMPARECEU, null, auditorio, usuario, null));

		List<ResumoDaSala> resumos = relatorioService.resumirSalas(PRIMEIRO_DE_DEZEMBRO, TRES_DE_DEZEMBRO, admin);

		assertEquals(1, resumoDa(resumos, sala).quantidade(StatusReserva.CONCLUIDA));
		assertEquals(0, resumoDa(resumos, sala).quantidade(StatusReserva.NAO_COMPARECEU));
		assertEquals(1, resumoDa(resumos, auditorio).quantidade(StatusReserva.NAO_COMPARECEU));
		assertEquals(0, resumoDa(resumos, auditorio).quantidade(StatusReserva.CONCLUIDA));
	}

	@Test
	void salaSemReservasApareceZeradaEOrdenadaPorNome() {
		Sala auditorio = gravarSala("Auditório");

		List<ResumoDaSala> resumos = relatorioService.resumirSalas(PRIMEIRO_DE_DEZEMBRO, TRES_DE_DEZEMBRO, admin);

		assertEquals(List.of(auditorio.getId(), sala.getId()), resumos.stream().map(r -> r.sala().getId()).toList());
		assertEquals(0, resumoDa(resumos, auditorio).total());
		assertNull(resumoDa(resumos, auditorio).taxaDeNaoComparecimento());
	}
}
