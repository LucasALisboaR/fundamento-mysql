package br.com.reserva.usuario;

import java.util.List;
import java.util.Optional;

import br.com.reserva.comum.Transacao;

/* Identificação sem senha (fora do escopo): a tela de entrada lista os usuários. */
public class UsuarioService {

	private final UsuarioDAO usuarioDAO = new UsuarioDAO();

	public List<Usuario> listarTodos() {
		return Transacao.ler(usuarioDAO::listarTodos);
	}

	public Optional<Usuario> buscar(Long id) {
		return Transacao.ler(session -> usuarioDAO.buscarPorId(session, id));
	}
}
