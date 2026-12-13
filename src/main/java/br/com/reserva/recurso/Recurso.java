package br.com.reserva.recurso;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

import br.com.reserva.comum.BaseEntity;

@Entity
@Table(name = "recurso")
public class Recurso extends BaseEntity {

	@Column(length = 80, nullable = false, unique = true)
	private String nome;

	public Recurso() {
	}

	public Recurso(String nome) {
		this.nome = nome;
	}

	public String getNome() {
		return nome;
	}

	public void setNome(String nome) {
		this.nome = nome;
	}

}
