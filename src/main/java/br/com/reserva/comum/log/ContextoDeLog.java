package br.com.reserva.comum.log;

import java.util.UUID;

/*
 * Quem está fazendo o quê, para cada linha de log da mesma thread:
 * id da requisição (ou do job) e id do usuário logado.
 *
 * Preenchido pelo RequisicaoFilter no início de cada requisição e pelo job da
 * RN09 a cada execução; SEMPRE limpo no finally (o Tomcat reaproveita threads).
 */
public final class ContextoDeLog {

	private static final ThreadLocal<String> REQUISICAO = new ThreadLocal<>();
	private static final ThreadLocal<Long> USUARIO = new ThreadLocal<>();

	private ContextoDeLog() {
	}

	public static void iniciar(String requisicao, Long usuarioId) {
		REQUISICAO.set(requisicao);
		USUARIO.set(usuarioId);
	}

	/** Atualiza o usuário no meio da requisição (ex.: logo depois de entrar). */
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

	/** Id curto (8 caracteres): suficiente para achar as linhas de uma requisição no log. */
	public static String novoId() {
		return UUID.randomUUID().toString().substring(0, 8);
	}
}
