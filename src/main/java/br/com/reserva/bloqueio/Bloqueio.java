package br.com.reserva.bloqueio;

import java.time.Instant;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.Table;

import br.com.reserva.comum.BaseEntity;
import br.com.reserva.sala.Sala;

@Entity
@Table(name = "bloqueio")
public class Bloqueio extends BaseEntity {
	
	@Column(name = "inicio_utc", nullable = false)
	private Instant inicioUtc;

	@Column(name = "fim_utc", nullable = false)
	private Instant fimUtc;

	@Column(nullable = false)
	private String motivo;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "sala_id", nullable = false)
	private Sala sala;

	public Bloqueio() {
	}

	public Bloqueio(Instant inicioUtc, Instant fimUtc, String motivo, Sala sala) {
		this.inicioUtc = inicioUtc;
		this.fimUtc = fimUtc;
		this.motivo = motivo;
		this.sala = sala;
	}

	public Instant getInicioUtc() {
		return inicioUtc;
	}

	public void setInicioUtc(Instant inicioUtc) {
		this.inicioUtc = inicioUtc;
	}

	public Instant getFimUtc() {
		return fimUtc;
	}

	public void setFimUtc(Instant fimUtc) {
		this.fimUtc = fimUtc;
	}

	public String getMotivo() {
		return motivo;
	}

	public void setMotivo(String motivo) {
		this.motivo = motivo;
	}

	public Sala getSala() {
		return sala;
	}

	public void setSala(Sala sala) {
		this.sala = sala;
	}

}
