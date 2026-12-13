package br.com.reserva.reserva;

import java.time.Instant;

/*
 * Última execução do job do ciclo de vida (RN09), para o /health dizer se ele
 * está rodando. Escrito pela thread do job, lido pelas requisições: os campos
 * são volatile e cada execução é gravada de uma vez (record imutável).
 */
public class EstadoDoJob {

	/** Guardado no ServletContext com este nome pelo CicloDeVidaListener. */
	public static final String ATRIBUTO = EstadoDoJob.class.getName();

	public record Execucao(Instant quando, boolean sucesso, int atualizadas, String erro) {
	}

	private final Instant iniciadoEm;
	private volatile Execucao ultima;
	private volatile Instant ultimoSucesso;

	public EstadoDoJob(Instant iniciadoEm) {
		this.iniciadoEm = iniciadoEm;
	}

	public void registrarSucesso(Instant quando, int atualizadas) {
		ultima = new Execucao(quando, true, atualizadas, null);
		ultimoSucesso = quando;
	}

	public void registrarFalha(Instant quando, Exception erro) {
		ultima = new Execucao(quando, false, 0, erro.getClass().getSimpleName() + ": " + erro.getMessage());
	}

	public Instant iniciadoEm() {
		return iniciadoEm;
	}

	/** null enquanto o job não rodou nenhuma vez. */
	public Execucao ultima() {
		return ultima;
	}

	/** null enquanto o job não teve nenhuma execução bem-sucedida. */
	public Instant ultimoSucesso() {
		return ultimoSucesso;
	}
}
