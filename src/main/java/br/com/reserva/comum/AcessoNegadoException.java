package br.com.reserva.comum;

/** O usuário não tem permissão para a operação (perfil ou dono da reserva). */
public class AcessoNegadoException extends RegraNegocioException {
	private static final long serialVersionUID = 1L;

	public static final String MENSAGEM_PADRAO = "Esta operação não é permitida.";

	public AcessoNegadoException() {
		super(MENSAGEM_PADRAO);
	}

	public AcessoNegadoException(String mensagem) {
		super(mensagem);
	}
}
