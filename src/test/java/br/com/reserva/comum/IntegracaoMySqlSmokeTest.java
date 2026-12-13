package br.com.reserva.comum;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.EnumSet;

import org.hibernate.Session;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import br.com.reserva.sala.Sala;

/*
 * Confere a infraestrutura: o container sobe, o script SQL cria o schema,
 * o Hibernate valida as entidades contra ele e uma Sala faz o caminho
 * completo (gravar -> ler) com fuso e dias de funcionamento preservados.
 */
class IntegracaoMySqlSmokeTest extends IntegracaoMySqlTest {

	@BeforeEach
	void limpar() {
		limparBanco();
	}

	@Test
	void gravaELeSalaNoMySqlDoContainer() {
		Sala sala = new Sala("Sala Smoke", 8, ZoneId.of("America/Sao_Paulo"),
				LocalTime.of(7, 0), LocalTime.of(20, 0));
		for (DayOfWeek dia : EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY)) {
			sala.addDiaFuncionamento(dia);
		}

		Long id;
		try (Session session = sessionFactory().openSession()) {
			session.beginTransaction();
			session.persist(sala);
			session.getTransaction().commit();
			id = sala.getId();
		}

		// Nova sessão: obriga a ler do banco, e não do cache da sessão anterior
		try (Session session = sessionFactory().openSession()) {
			Sala lida = session.get(Sala.class, id);
			assertEquals(ZoneId.of("America/Sao_Paulo"), lida.getFuso());
			assertEquals(EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY), lida.getDiasFuncionamento());
		}
	}
}
