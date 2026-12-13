package br.com.reserva.comum;

/*
 * Violação de uma regra de negócio. A mensagem vai direto para a tela, por
 * isso é escrita para o usuário. Subclasses dizem o TIPO do problema
 * (NaoEncontradoException, AcessoNegadoException) sem mudar a mensagem:
 * quem só trata RegraNegocioException continua funcionando.
 */
public class RegraNegocioException extends RuntimeException {
	private static final long serialVersionUID = 1L;

	public RegraNegocioException(String mensagem) {
		super(mensagem);
	}
}
