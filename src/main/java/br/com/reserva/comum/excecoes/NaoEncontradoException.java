package br.com.reserva.comum.excecoes;

public class NaoEncontradoException extends RegraNegocioException {
	private static final long serialVersionUID = 1L;

	public NaoEncontradoException(String mensagem) {
		super(mensagem);
	}
}
