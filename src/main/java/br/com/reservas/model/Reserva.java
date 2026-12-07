package br.com.reservas.model;

import java.time.Instant;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.FetchType;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.Table;

@Entity
@Table(name = "reserva")
public class Reserva extends BaseEntity {
	
	@Column(nullable = false, length = 120)
	private String titulo;

	@Column(name = "inicio_utc", nullable = false)
	private Instant inicio;

	@Column(name = "fim_utc", nullable = false)
	private Instant fim;

	@Column(nullable = false)
	private Integer participantes;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private StatusReserva status;

	@Column(name = "checkin_em")
	private Instant checkinEm;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "sala_id", nullable = false)
	private Sala sala;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "usuario_id", nullable = false)
	private Usuario usuario;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "serie_id")
	private SerieReserva serie;

	public Reserva() {
	}

	public Reserva(String titulo, Instant inicio, Instant fim, Integer participantes, StatusReserva status,
			Instant checkinEm, Sala sala, Usuario usuario, SerieReserva serie) {
		this.titulo = titulo;
		this.inicio = inicio;
		this.fim = fim;
		this.participantes = participantes;
		this.status = status;
		this.checkinEm = checkinEm;
		this.sala = sala;
		this.usuario = usuario;
		this.serie = serie;
	}

	public String getTitulo() {
		return titulo;
	}

	public void setTitulo(String titulo) {
		this.titulo = titulo;
	}

	public Instant getInicio() {
		return inicio;
	}

	public void setInicio(Instant inicio) {
		this.inicio = inicio;
	}

	public Instant getFim() {
		return fim;
	}

	public void setFim(Instant fim) {
		this.fim = fim;
	}

	public Integer getParticipantes() {
		return participantes;
	}

	public void setParticipantes(Integer participantes) {
		this.participantes = participantes;
	}

	public StatusReserva getStatus() {
		return status;
	}

	public void setStatus(StatusReserva status) {
		this.status = status;
	}

	public Instant getCheckinEm() {
		return checkinEm;
	}

	public void setCheckinEm(Instant checkinEm) {
		this.checkinEm = checkinEm;
	}

	public Sala getSala() {
		return sala;
	}

	public void setSala(Sala sala) {
		this.sala = sala;
	}

	public Usuario getUsuario() {
		return usuario;
	}

	public void setUsuario(Usuario usuario) {
		this.usuario = usuario;
	}

	public SerieReserva getSerie() {
		return serie;
	}

	public void setSerie(SerieReserva serie) {
		this.serie = serie;
	}

}
