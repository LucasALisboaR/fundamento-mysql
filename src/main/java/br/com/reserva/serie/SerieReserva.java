package br.com.reserva.serie;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.FetchType;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.PostLoad;
import javax.persistence.PrePersist;
import javax.persistence.Table;
import javax.persistence.Transient;

import br.com.reserva.comum.BaseEntity;
import br.com.reserva.usuario.Usuario;

@Entity
@Table(name = "serie_reserva")
public class SerieReserva extends BaseEntity {

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 10)
	private TipoRecorrencia tipo;

	@Column(name = "dias_semana", length = 60)
	private String diasSemanaTexto;
	
	@Transient
	private Set<DayOfWeek> diasSemana = new HashSet<>();

	@Column(name = "data_fim", nullable = false)
	private LocalDate dataFim;
	
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "usuario_id", nullable = false)
	private Usuario usuario;
	
	
	public SerieReserva() {
	}

	public SerieReserva(TipoRecorrencia tipo, LocalDate dataFim, Usuario usuario) {
		this.tipo = tipo;
		this.dataFim = dataFim;
		this.usuario = usuario;
	}

	@PostLoad
	private void depoisDeLer() {
		diasSemana.clear();
	    if (diasSemanaTexto != null && !diasSemanaTexto.isEmpty()) {
	        for (String nome : diasSemanaTexto.split(",")) {
	        	diasSemana.add(DayOfWeek.valueOf(nome));
	        }
	    }
	}
	
	@PrePersist
	private void atualizarTexto() {
		diasSemanaTexto = diasSemana.stream()
	            .map(DayOfWeek::name)
	            .collect(Collectors.joining(","));
	}

	public TipoRecorrencia getTipo() {
		return tipo;
	}

	public void setTipo(TipoRecorrencia tipo) {
		this.tipo = tipo;
	}

	public Set<DayOfWeek> getDiasSemana() {
		return Collections.unmodifiableSet(diasSemana);
	}

	public void addDiaSemana(DayOfWeek dia) {
		this.diasSemana.add(dia);
		atualizarTexto();
	}

	public void removeDiaSemana(DayOfWeek dia) {
		this.diasSemana.remove(dia);
		atualizarTexto();
	}

	public LocalDate getDataFim() {
		return dataFim;
	}

	public void setDataFim(LocalDate dataFim) {
		this.dataFim = dataFim;
	}

	public Usuario getUsuario() {
		return usuario;
	}

	public void setUsuario(Usuario usuario) {
		this.usuario = usuario;
	}
	

}
