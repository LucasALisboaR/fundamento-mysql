package br.com.reserva.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.EnumSet;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import br.com.reserva.model.Reserva;
import br.com.reserva.model.Sala;
import br.com.reserva.model.StatusReserva;

class ReservaServiceTest {

    private static final ZoneId SP = ZoneId.of("America/Sao_Paulo");

    // "Agora" fixo: segunda-feira 07/12/2026, 09:00 em São Paulo (12:00 UTC)
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-07T12:00:00Z"), ZoneOffset.UTC);
    private final ReservaService service = new ReservaService(clock);

    private Sala sala;

    @BeforeEach // roda antes de CADA teste: cada um começa com uma sala nova
    void prepararSala() {
        sala = new Sala("Sala Teste", 10, SP, LocalTime.of(7, 0), LocalTime.of(20, 0));
        for (DayOfWeek dia : EnumSet.range(DayOfWeek.TUESDAY, DayOfWeek.FRIDAY)) {
            sala.addDiaFuncionamento(dia);
        }
    }

    // Helper: monta uma reserva a partir de horários LOCAIS de São Paulo
    private Reserva reserva(String inicioLocal, String fimLocal, int participantes) {
        Instant inicio = LocalDateTime.parse(inicioLocal).atZone(SP).toInstant();
        Instant fim = LocalDateTime.parse(fimLocal).atZone(SP).toInstant();
        return new Reserva("Reunião", inicio, fim, participantes, StatusReserva.CONFIRMADA, null, sala, null, null);
    }

    @Test
    void reservaValidaNaoLancaExcecao() {
        Reserva r = reserva("2026-12-08T10:00", "2026-12-08T11:00", 5);
        assertDoesNotThrow(() -> service.validar(r));
    }
    
    @Test
    void fimNaoPodeSerAntesDoInicio() {
        Reserva r = reserva("2026-12-07T08:30", "2026-12-07T08:00", 5);
        RegraNegocioException e = assertThrows(RegraNegocioException.class, () -> service.validar(r));
        assertEquals("O fim da reserva deve ser depois do inicio.", e.getMessage());
    }
    
    @Test
    void reservaDeveSerMultiploDe15() {
        Reserva r = reserva("2026-12-07T08:33", "2026-12-07T09:00", 5);
        RegraNegocioException e = assertThrows(RegraNegocioException.class, () -> service.validar(r));
        assertEquals("Os horários devem ser múltiplos de 15 minutos (ex.: 00, 15, 30, 45).", e.getMessage());
    }
    
    @Test
    void duracaoDaReservaMax() {
        Reserva r = reserva("2026-12-07T08:30", "2026-12-07T15:00", 5);
        RegraNegocioException e = assertThrows(RegraNegocioException.class, () -> service.validar(r));
        assertEquals("A duração deve ser de no mínimo 15 minutos e no máximo 4 horas.", e.getMessage());
    }

    @Test
    void naoPodeReservarNoPassado() {
        Reserva r = reserva("2026-12-07T08:00", "2026-12-07T08:30", 5);
        RegraNegocioException e = assertThrows(RegraNegocioException.class, () -> service.validar(r));
        assertEquals("Não é possível fazer reservas no passado.", e.getMessage());    }
    
    @Test
    void naoPodeReservarParaAlemDe60Dias() {
        Reserva r = reserva("2027-02-08T10:00", "2027-02-08T10:30", 5);
        RegraNegocioException e = assertThrows(RegraNegocioException.class, () -> service.validar(r));
        assertEquals("A antecedência máxima para reserva é de 60 dias.", e.getMessage());
    }
    
    @Test
    void naoPodeReservarForaDosDiasDeFuncionamentoDaSala() {
        Reserva r = reserva("2026-12-14T08:00", "2026-12-14T08:30", 5);
        RegraNegocioException e = assertThrows(RegraNegocioException.class, () -> service.validar(r));
        assertEquals("A sala não funciona neste dia da semana.", e.getMessage());
    }

    
    @Test
    void naoPodeReservarParaAntesDaAberturaSala() {
        Reserva r = reserva("2026-12-09T06:45", "2026-12-09T07:30", 5);
        RegraNegocioException e = assertThrows(RegraNegocioException.class, () -> service.validar(r));
        assertEquals("Horário fora do funcionamento da sala (07:00 às 20:00).", e.getMessage());
    }
    
    @Test
    void naoPodeReservarParaDepoisDoHorarioDaSala() {
        Reserva r = reserva("2026-12-08T20:00", "2026-12-08T23:00", 5);
        RegraNegocioException e = assertThrows(RegraNegocioException.class, () -> service.validar(r));
        assertEquals("Horário fora do funcionamento da sala (07:00 às 20:00).", e.getMessage());
    }
    
    @Test
    void numeroDeParticipantesInvalidos() {
        Reserva r = reserva("2026-12-08T18:00", "2026-12-08T19:00", 0);
        RegraNegocioException e = assertThrows(RegraNegocioException.class, () -> service.validar(r));
        assertEquals("A reserva deve possuir pelo menos 1 participante.", e.getMessage());
    }
    
    @Test
    void numeroDeParticipantesMaiorQueOLimite() {
        Reserva r = reserva("2026-12-08T18:00", "2026-12-08T19:00", 20);
        RegraNegocioException e = assertThrows(RegraNegocioException.class, () -> service.validar(r));
        assertEquals("O número de participantes excede a capacidade da sala.", e.getMessage());
    }

    @Test
    void testeOsLimitesDasRegrasTerminaNoHorarioDeFechamento() {
        Reserva r = reserva("2026-12-08T16:00", "2026-12-08T20:00", 10);
        assertDoesNotThrow(() -> service.validar(r));
    }
    
    @Test
    void testeOsLimitesDasRegrasIniciaNoHorarioDeAbertura() {
        Reserva r = reserva("2026-12-09T07:00", "2026-12-09T11:00", 10);
        assertDoesNotThrow(() -> service.validar(r));
    }
}
