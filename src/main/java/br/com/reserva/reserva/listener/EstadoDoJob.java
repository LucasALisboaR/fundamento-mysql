package br.com.reserva.reserva.listener;

import java.time.Instant;

public class EstadoDoJob {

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

	public Execucao ultima() {
		return ultima;
	}

	public Instant ultimoSucesso() {
		return ultimoSucesso;
	}
}
