package br.com.reserva.saude;

import java.time.Instant;

/**
 * Resposta do /health. {@code ok} = banco respondendo e job da RN09 em dia.
 *
 * @param banco      UP ou DOWN
 * @param job        OK, INICIANDO (ainda não rodou, mas acabou de subir) ou ATRASADO
 */
public record Saude(boolean ok, String banco, long bancoMs, String erroBanco, String job, Instant ultimaExecucaoJob,
		Instant ultimoSucessoJob, String erroJob) {

	/** JSON escrito à mão: são poucos campos e o projeto não usa biblioteca de JSON. */
	public String json() {
		return "{" + campo("status", ok ? "UP" : "DOWN") + ","
				+ "\"banco\":{" + campo("status", banco) + ",\"tempoMs\":" + bancoMs + "," + campo("erro", erroBanco)
				+ "},"
				+ "\"jobCicloDeVida\":{" + campo("status", job) + "," + campo("ultimaExecucao", ultimaExecucaoJob)
				+ "," + campo("ultimoSucesso", ultimoSucessoJob) + "," + campo("erro", erroJob) + "}"
				+ "}";
	}

	private static String campo(String nome, Object valor) {
		return "\"" + nome + "\":" + (valor == null ? "null" : "\"" + escapar(valor.toString()) + "\"");
	}

	private static String escapar(String texto) {
		StringBuilder s = new StringBuilder();
		for (char c : texto.toCharArray()) {
			switch (c) {
			case '"' -> s.append("\\\"");
			case '\\' -> s.append("\\\\");
			case '\n' -> s.append("\\n");
			case '\r' -> s.append("\\r");
			case '\t' -> s.append("\\t");
			default -> {
				if (c < 0x20) {
					s.append(String.format("\\u%04x", (int) c));
				} else {
					s.append(c);
				}
			}
			}
		}
		return s.toString();
	}
}
