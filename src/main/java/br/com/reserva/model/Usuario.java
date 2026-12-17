package br.com.reserva.model;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.Table;

@Entity
@Table(name = "usuario")
public class Usuario extends BaseEntity {

	@Column(length = 120, nullable = false)
	private String nome;

	@Enumerated(EnumType.STRING)
	@Column(length = 20, nullable = false)
	private Perfil perfil;
	
	@Column(name = "bloqueio_user", nullable = false)
	private Boolean bloqueio = false;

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

	public Perfil getPerfil() {
		return perfil;
	}

	public void setPerfil(Perfil perfil) {
		this.perfil = perfil;
	}

	public Boolean getBloqueio() {
		return bloqueio;
	}

	public void setBloqueio(Boolean bloqueio) {
		this.bloqueio = bloqueio;
	}
	
	public boolean usuarioAdministrador() {
		return getPerfil().equals(Perfil.ADMINISTRADOR);
	}

}
