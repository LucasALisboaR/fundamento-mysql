package br.com.reserva.sala;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Collectors;

import org.hibernate.Session;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import br.com.reserva.comum.ReservaIntegracaoBase;
import br.com.reserva.recurso.Recurso;
import br.com.reserva.usuario.Usuario;
import br.com.reserva.usuario.enums.Perfil;

class SalaServiceTest extends ReservaIntegracaoBase {

	private final SalaService salaService = new SalaService(clock);

	private Usuario admin;
	private Sala salaHelper;

	@BeforeEach
	void prepararAdmin() {
		admin = gravarUsuario("Admin", Perfil.ADMINISTRADOR);
		salaHelper = gravarSala("Teste");
	}

	private Sala salaNoBanco(Long id) {
		try (Session session = sessionFactory().openSession()) {
			return session.find(Sala.class, id);
		}
	}

	private Set<Long> idsDosRecursos(Sala sala) {
		return sala.getRecursos().stream().map(Recurso::getId).collect(Collectors.toSet());
	}

	@Test
	void criaSalaSemRecurso() {
		Sala criada = salaService.criar("Sala Teste", 10, SP, LocalTime.of(7, 0), LocalTime.of(20, 0),
				EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY), Set.of(), admin);

		Sala noBanco = salaNoBanco(criada.getId());
		assertEquals("Sala Teste", noBanco.getNome());
		assertEquals(LocalTime.of(7, 0), noBanco.getAbertura());
		assertEquals(LocalTime.of(20, 0), noBanco.getFechamento());
		assertEquals(EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY), noBanco.getDiasFuncionamento());
		assertTrue(noBanco.getRecursos().isEmpty());
	}

	@Test
	void criaSalaComRecurso() {
		Recurso tv = gravarRecurso("TV");

		Sala criada = salaService.criar("Sala Teste", 10, SP, LocalTime.of(7, 0), LocalTime.of(20, 0),
				EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY), Set.of(tv.getId()), admin);

		assertEquals(Set.of(tv.getId()), idsDosRecursos(salaNoBanco(criada.getId())));
	}
	
	@Test
	void adicionaRecurso() {
		Recurso tv = gravarRecurso("TV");

		salaService.definirRecursos(salaHelper.getId(), Set.of(tv.getId()), admin);
		assertEquals(Set.of(tv.getId()), idsDosRecursos(salaNoBanco(salaHelper.getId())));
	}
	
	@Test
	void removeRecurso() {
		salaService.definirRecursos(salaHelper.getId(), Set.of(), admin);
		assertEquals(Set.of(), idsDosRecursos(salaNoBanco(salaHelper.getId())));
	}
}