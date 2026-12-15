package br.com.reserva.comum.excecoes;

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
