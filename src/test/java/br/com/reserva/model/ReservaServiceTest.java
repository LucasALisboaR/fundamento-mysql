package br.com.reserva.model;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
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

import br.com.reserva.service.RegraNegocioException;
import br.com.reserva.service.ReservaService;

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
        assertThrows(RegraNegocioException.class, () -> service.validar(r));
    }
    
    @Test
    void reservaDeveSerMultiploDe15() {
        Reserva r = reserva("2026-12-07T08:33", "2026-12-07T09:00", 5);
        assertThrows(RegraNegocioException.class, () -> service.validar(r));
    }
    
    @Test
    void duracaoDaReservaMin() {
        Reserva r = reserva("2026-12-07T08:30", "2026-12-07T08:40", 5);
        assertThrows(RegraNegocioException.class, () -> service.validar(r));
    }
    
    @Test
    void duracaoDaReservaMax() {
        Reserva r = reserva("2026-12-07T08:30", "2026-12-07T15:00", 5);
        assertThrows(RegraNegocioException.class, () -> service.validar(r));
    }

    @Test
    void naoPodeReservarNoPassado() {
        Reserva r = reserva("2026-12-07T08:00", "2026-12-07T08:30", 5);
        assertThrows(RegraNegocioException.class, () -> service.validar(r));
    }
    
    @Test
    void naoPodeReservarParaAlemDe60Dias() {
        Reserva r = reserva("2026-12-07T08:00", "2027-12-07T08:30", 5);
        assertThrows(RegraNegocioException.class, () -> service.validar(r));
    }
    
    @Test
    void naoPodeReservarForaDosDiasDeFuncionamentoDaSala() {
        Reserva r = reserva("2026-12-13T08:00", "2027-12-13T08:30", 5);
        assertThrows(RegraNegocioException.class, () -> service.validar(r));
    }

}
