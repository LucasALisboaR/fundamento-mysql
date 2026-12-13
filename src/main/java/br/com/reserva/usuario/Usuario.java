package br.com.reserva.usuario;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.Table;

import br.com.reserva.comum.BaseEntity;

@Entity
@Table(name = "usuario")
public class Usuario extends BaseEntity {

	@Column(length = 120, nullable = false)
	private String nome;

	@Enumerated(EnumType.STRING)
	@Column(length = 20, nullable = false)
	private Perfil perfil;

	public Usuario() {
	}

	public Usuario(String nome, Perfil perfil) {
		this.nome = nome;
		this.perfil = perfil;
	}

	public String getNome() {
		return nome;
	}

	public void setNome(String nome) {
		this.nome = nome;
	}

	public boolean ehAdministrador() {
		return perfil == Perfil.ADMINISTRADOR;
	}

	/*
	 * Mesmo usuário, comparando pelo id: a sessão HTTP guarda uma cópia, não a
	 * entidade gerenciada. Usa getId() do outro porque ele pode ser um proxy LAZY
	 * do Hibernate, que responde o id sem ir ao banco.
	 */
	public boolean mesmoQue(Usuario outro) {
		return outro != null && getId() != null && getId().equals(outro.getId());
	}

	public Perfil getPerfil() {
		return perfil;
	}

	public void setPerfil(Perfil perfil) {
		this.perfil = perfil;
	}

}
