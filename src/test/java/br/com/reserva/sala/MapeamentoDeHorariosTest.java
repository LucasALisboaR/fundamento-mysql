package br.com.reserva.sala;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;

import org.hibernate.Session;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import br.com.reserva.comum.IntegracaoMySqlTest;
import br.com.reserva.serie.SerieReserva;
import br.com.reserva.serie.enums.TipoRecorrencia;
import br.com.reserva.usuario.Usuario;
import br.com.reserva.usuario.enums.Perfil;

/*
 * Prova que horários/datas LOCAIS (LocalTime, LocalDate) chegam ao banco
 * exatamente como estão no Java, sem conversão de fuso.
 *
 * Por que consultar a coluna com SQL nativo?
 * Se o Hibernate somar +3h ao gravar e subtrair 3h ao ler, gravar e reler
 * pelo Hibernate devolve o mesmo valor e o teste passaria COM o bug.
 * Só olhando o que está de fato na coluna dá para ver o erro.
 *
 * CAST(... AS CHAR) faz o MySQL devolver texto ("07:00:00"). Se pedíssemos
 * a coluna TIME pura, o Hibernate a leria como horário e poderia aplicar a
 * mesma conversão de fuso que estamos tentando detectar.
 */
class MapeamentoDeHorariosTest extends IntegracaoMySqlTest {

	private static final ZoneId SP = ZoneId.of("America/Sao_Paulo");

	@BeforeEach
	void limpar() {
		limparBanco();
	}

	@Test
	void salaQueFechaDepoisDas21GravaOHorarioLocalNaColuna() {
		// Antes da correção, 22:00 virava 01:00 no banco e o CHECK (fechamento > abertura) recusava
		Sala sala = new Sala("Sala Noturna", 10, SP, LocalTime.of(7, 0), LocalTime.of(22, 0));
		gravar(sala);

		assertEquals("07:00:00", textoDaColuna("hora_abertura", sala.getId()));
		assertEquals("22:00:00", textoDaColuna("hora_fechamento", sala.getId()));

		// e o Java relê os mesmos valores
		try (Session session = sessionFactory().openSession()) {
			Sala lida = session.find(Sala.class, sala.getId());
			assertEquals(LocalTime.of(7, 0), lida.getAbertura());
			assertEquals(LocalTime.of(22, 0), lida.getFechamento());
		}
	}

	@Test
	void salaInseridaPorSqlELidaComOMesmoHorario() {
		// Como as salas do script docker/init: gravadas direto em SQL, sem o Hibernate.
		// Antes da correção, o Java enxergava 04:00–17:00.
		try (Session session = sessionFactory().openSession()) {
			session.beginTransaction();
			session.createNativeQuery("INSERT INTO sala (nome, capacidade, fuso_horario, hora_abertura, "
					+ "hora_fechamento, dias_funcionamento) VALUES ('Sala Script', 8, 'America/Sao_Paulo', "
					+ "'07:00:00', '20:00:00', 'MONDAY')").executeUpdate();
			session.getTransaction().commit();
		}

		try (Session session = sessionFactory().openSession()) {
			Sala lida = session.createQuery("from Sala s where s.nome = 'Sala Script'", Sala.class).getSingleResult();
			assertEquals(LocalTime.of(7, 0), lida.getAbertura());
			assertEquals(LocalTime.of(20, 0), lida.getFechamento());
		}
	}

	@Test
	void dataFimDaSerieGravaADataLocalNaColuna() {
		// Verificação pedida no AGENTS.md (item 2.1): LocalDate pode "voltar um dia".
		// Se ESTE teste falhar, SerieReserva.dataFim precisa de um converter como o de LocalTime.
		Usuario usuario = new Usuario("Dono", Perfil.COLABORADOR);
		SerieReserva serie = new SerieReserva(TipoRecorrencia.SEMANAL, LocalDate.of(2027, 1, 15), usuario);
		try (Session session = sessionFactory().openSession()) {
			session.beginTransaction();
			session.persist(usuario);
			session.persist(serie);
			session.getTransaction().commit();
		}

		try (Session session = sessionFactory().openSession()) {
			String noBanco = (String) session
					.createNativeQuery("SELECT CAST(data_fim AS CHAR) FROM serie_reserva WHERE id = :id")
					.setParameter("id", serie.getId()).getSingleResult();
			assertEquals("2027-01-15", noBanco);

			assertEquals(LocalDate.of(2027, 1, 15), session.find(SerieReserva.class, serie.getId()).getDataFim());
		}
	}

	private void gravar(Sala sala) {
		try (Session session = sessionFactory().openSession()) {
			session.beginTransaction();
			session.persist(sala);
			session.getTransaction().commit();
		}
	}

	private String textoDaColuna(String coluna, Long salaId) {
		try (Session session = sessionFactory().openSession()) {
			return (String) session
					.createNativeQuery("SELECT CAST(" + coluna + " AS CHAR) FROM sala WHERE id = :id")
					.setParameter("id", salaId).getSingleResult();
		}
	}
}
