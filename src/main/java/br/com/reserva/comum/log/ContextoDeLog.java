package br.com.reserva.comum.log;

import java.util.UUID;

public final class ContextoDeLog {

	private static final ThreadLocal<String> REQUISICAO = new ThreadLocal<>();
	private static final ThreadLocal<Long> USUARIO = new ThreadLocal<>();

	private ContextoDeLog() {
	}

	public static void iniciar(String requisicao, Long usuarioId) {
		REQUISICAO.set(requisicao);
		USUARIO.set(usuarioId);
	}

	public static void definirUsuario(Long usuarioId) {
		USUARIO.set(usuarioId);
	}

	public static String requisicao() {
		return REQUISICAO.get();
	}

	public static Long usuario() {
		return USUARIO.get();
	}

	public static void limpar() {
		REQUISICAO.remove();
		USUARIO.remove();
	}

	public static String novoId() {
		return UUID.randomUUID().toString().substring(0, 8);
	}
}
