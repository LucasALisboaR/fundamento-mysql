package br.com.reserva.comum;

/** O registro pedido não existe (reserva, sala, recurso...). */
public class NaoEncontradoException extends RegraNegocioException {
	private static final long serialVersionUID = 1L;

	public NaoEncontradoException(String mensagem) {
		super(mensagem);
	}
}
