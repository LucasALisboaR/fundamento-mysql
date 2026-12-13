package br.com.reserva.saude;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

import br.com.reserva.comum.Transacao;
import br.com.reserva.reserva.EstadoDoJob;

/*
 * Confere o que a aplicação precisa para funcionar:
 * - o banco responde a um SELECT 1 (pelo mesmo pool c3p0 das telas);
 * - o job da RN09 (roda a cada 1 min) teve sucesso há no máximo ATRASO_MAXIMO.
 *   Logo depois da subida, sem nenhuma execução ainda, ele está INICIANDO.
 */
public class VerificadorDeSaude {

	static final Duration ATRASO_MAXIMO = Duration.ofMinutes(3);

	private final Clock clock;

	public VerificadorDeSaude(Clock clock) {
		this.clock = clock;
	}

	public Saude verificar(EstadoDoJob estado) {
		long inicio = System.nanoTime();
		String banco = "UP";
		String erroBanco = null;
		try {
			Transacao.ler(session -> session.createNativeQuery("SELECT 1").getSingleResult());
		} catch (RuntimeException e) {
			banco = "DOWN";
			erroBanco = e.getClass().getSimpleName() + ": " + e.getMessage();
		}
		long bancoMs = (System.nanoTime() - inicio) / 1_000_000;

		String job = situacaoDoJob(estado);
		boolean ok = banco.equals("UP") && !job.equals("ATRASADO");

		EstadoDoJob.Execucao ultima = estado == null ? null : estado.ultima();
		return new Saude(ok, banco, bancoMs, erroBanco, job, ultima == null ? null : ultima.quando(),
				estado == null ? null : estado.ultimoSucesso(),
				ultima == null || ultima.sucesso() ? null : ultima.erro());
	}

	private String situacaoDoJob(EstadoDoJob estado) {
		if (estado == null) {
			return "ATRASADO"; // o listener não subiu
		}
		Instant agora = clock.instant();
		Instant referencia = estado.ultimoSucesso() != null ? estado.ultimoSucesso() : estado.iniciadoEm();
		boolean emDia = !referencia.plus(ATRASO_MAXIMO).isBefore(agora);
		if (estado.ultimoSucesso() == null) {
			return emDia ? "INICIANDO" : "ATRASADO";
		}
		return emDia ? "OK" : "ATRASADO";
	}
}
