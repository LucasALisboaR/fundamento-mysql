package br.com.reserva.recurso;

import java.util.List;

import br.com.reserva.comum.AcessoNegadoException;
import br.com.reserva.comum.NaoEncontradoException;
import br.com.reserva.comum.RegraNegocioException;
import br.com.reserva.comum.Transacao;
import br.com.reserva.comum.log.Eventos;
import br.com.reserva.usuario.Usuario;

public class RecursoService {

	private static final String RECURSO_NAO_ENCONTRADO = "Recurso não encontrado.";

	private final RecursoDAO recursoDao = new RecursoDAO();

	public List<Recurso> listarTodos() {
		return Transacao.ler(recursoDao::listarTodos);
	}

	public Recurso criar(String nome, Usuario usuario) {
		Recurso criado = Transacao.executar(session -> {
			validaRecurso(usuario, nome);

			boolean nomeJaExiste = recursoDao.existeComNome(session, nome.trim(), null);
			if (nomeJaExiste) {
				throw new RegraNegocioException("Já existe um recurso com nome informado.");
			}

			Recurso recurso = new Recurso(nome.trim());
			session.persist(recurso);
			return recurso;
		});
		Eventos.registrar("Recurso " + criado.getId() + " (\"" + criado.getNome() + "\") criado.");
		return criado;
	}

	public Recurso alterar(Long recursoId, String nome, Usuario usuario) {
		Recurso alterado = Transacao.executar(session -> {
			validaRecurso(usuario, nome);
			Recurso recurso = recursoDao.buscarPorId(session, recursoId)
					.orElseThrow(() -> new NaoEncontradoException(RECURSO_NAO_ENCONTRADO));

			boolean nomeJaExiste = recursoDao.existeComNome(session, nome.trim(), recursoId);
			if (nomeJaExiste) {
				throw new RegraNegocioException("Já existe um recurso com nome informado.");
			}

			recurso.setNome(nome.trim());
			return recurso;
		});
		Eventos.registrar("Recurso " + recursoId + " renomeado para \"" + alterado.getNome() + "\".");
		return alterado;
	}

	public void excluir(Long recursoId, Usuario usuario) {
		Transacao.executarSemRetorno(session -> {
			if (!usuario.ehAdministrador()) {
				throw new AcessoNegadoException();
			}

			Recurso recurso = recursoDao.buscarPorId(session, recursoId)
					.orElseThrow(() -> new NaoEncontradoException(RECURSO_NAO_ENCONTRADO));

			// Recurso em uso numa sala violaria a FK de sala_recurso.
			if (recursoDao.buscaSeRecursoEstaEmUso(session, recursoId)) {
				throw new RegraNegocioException("O recurso está em uso e não pode ser excluído.");
			}

			session.delete(recurso);
		});
		Eventos.registrar("Recurso " + recursoId + " excluído.");
	}

	private void validaRecurso(Usuario usuario, String nome) {
		if (!usuario.ehAdministrador()) {
			throw new AcessoNegadoException();
		}

		if (nome == null || nome.isBlank()) {
			throw new RegraNegocioException("O nome do recurso não pode ser vazio.");
		}
	}
}
