package br.com.reservas.model;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

@Entity
@Table(name = "recurso")
public class Recurso extends BaseEntity {

	@Column(length = 80, nullable = false, unique = true)
	private String name;

	public Recurso() {
	}

	public Recurso(String name) {
		this.name = name;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

}
