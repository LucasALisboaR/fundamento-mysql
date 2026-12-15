package br.com.reserva.usuario;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.Table;

import br.com.reserva.comum.BaseEntity;
import br.com.reserva.usuario.enums.Perfil;

@Entity
@Table(name = "usuario")
public class Usuario extends BaseEntity {

	@Column(length = 120, nullable = false)
	private String nome;

	@Enumerated(EnumType.STRING)
	@Column(length = 20, nullable = false)
	private Perfil perfil;
	
	@Column(nullable = false)
	private Boolean ativo = true;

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

	public boolean mesmoQue(Usuario outro) {
		return outro != null && getId() != null && getId().equals(outro.getId());
	}
	
	public boolean mesmoQuePorId(Long outroId) {
		return outroId != null && getId() != null && getId().equals(outroId);
	}

	public Perfil getPerfil() {
		return perfil;
	}

	public void setPerfil(Perfil perfil) {
		this.perfil = perfil;
	}
	
	
	public boolean isAtivo(){
		return ativo;
	}
	
	public void desativaUsuario() {
		ativo = false;
	}
	
	public void ativaUsuario() {
		ativo = true;
	}


}
