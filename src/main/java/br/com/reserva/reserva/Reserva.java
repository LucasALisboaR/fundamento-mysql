package br.com.reserva.reserva;

import java.time.Duration;
import java.time.Instant;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.FetchType;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.Table;

import br.com.reserva.comum.BaseEntity;
import br.com.reserva.comum.Intervalo;
import br.com.reserva.comum.RegraNegocioException;
import br.com.reserva.sala.Sala;
import br.com.reserva.serie.SerieReserva;
import br.com.reserva.usuario.Usuario;

@Entity
@Table(name = "reserva")
public class Reserva extends BaseEntity {

	/*
	 * RN09: o check-in vale do início até o fim do minuto 15 (reserva às 10:00 aceita até 10:15:59).
	 * A mesma constante decide o botão na tela e o job que marca NAO_COMPARECEU
	 * (inicio + LIMITE_CHECKIN <= agora), sem sobreposição nem buraco entre as regras.
	 */
	public static final Duration LIMITE_CHECKIN = Duration.ofMinutes(16);
	
	@Column(nullable = false, length = 120)
	private String titulo;

	@Column(name = "inicio_utc", nullable = false)
	private Instant inicioUtc;

	@Column(name = "fim_utc", nullable = false)
	private Instant fimUtc;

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

	public Reserva(String titulo, Instant inicioUtc, Instant fimUtc, Integer participantes, StatusReserva status,
			Instant checkinEm, Sala sala, Usuario usuario, SerieReserva serie) {
		this.titulo = titulo;
		this.inicioUtc = inicioUtc;
		this.fimUtc = fimUtc;
		this.participantes = participantes;
		this.status = status;
		this.checkinEm = checkinEm;
		this.sala = sala;
		this.usuario = usuario;
		this.serie = serie;
	}

	// ---- Regras da própria reserva (sem banco) ----

	public Intervalo intervalo() {
		return new Intervalo(inicioUtc, fimUtc);
	}

	public boolean ehDe(Usuario outro) {
		// Chama no 'outro' (entidade comum): 'usuario' pode ser proxy LAZY e não deve ser carregado.
		return outro != null && outro.mesmoQue(usuario);
	}

	/** Cancelar: o dono ou um administrador. Check-in e edição são só do dono ({@link #ehDe}). */
	public boolean podeSerGerenciadaPor(Usuario outro) {
		return ehDe(outro) || outro.ehAdministrador();
	}

	public boolean jaComecou(Instant agora) {
		return !inicioUtc.isAfter(agora);
	}

	/** RN09: janela [inicio, inicio + LIMITE_CHECKIN). */
	public boolean dentroDaJanelaDeCheckin(Instant agora) {
		return !agora.isBefore(inicioUtc) && agora.isBefore(inicioUtc.plus(LIMITE_CHECKIN));
	}

	public boolean aguardandoCheckin(Instant agora) {
		return status == StatusReserva.CONFIRMADA && dentroDaJanelaDeCheckin(agora);
	}

	/** Edição e cancelamento: só CONFIRMADA que ainda não começou (RN10). */
	public boolean podeSerAlterada(Instant agora) {
		return status == StatusReserva.CONFIRMADA && !jaComecou(agora);
	}

	public boolean podeSerCanceladaPor(Usuario outro, Instant agora) {
		return podeSerAlterada(agora) && podeSerGerenciadaPor(outro);
	}

	/** RN08: CONFIRMADA → CANCELADA. Permissão e horário são checados por quem chama. */
	public void cancelar() {
		if (!status.podeIrPara(StatusReserva.CANCELADA)) {
			throw new RegraNegocioException("A reserva não pode ser cancelada.");
		}
		status = StatusReserva.CANCELADA;
	}

	/** RN08/RN09: CONFIRMADA → EM_USO, registrando o momento do check-in. */
	public void registrarCheckin(Instant agora) {
		if (!status.podeIrPara(StatusReserva.EM_USO)) {
			throw new RegraNegocioException("A reserva não pode ser considerada em uso.");
		}
		status = StatusReserva.EM_USO;
		checkinEm = agora;
	}

	public boolean deSerie() {
		return serie != null;
	}

	public String getTitulo() {
		return titulo;
	}

	public void setTitulo(String titulo) {
		this.titulo = titulo;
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
