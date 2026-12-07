package br.com.reservas.model;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

import javax.persistence.Column;
import javax.persistence.Convert;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.JoinColumn;
import javax.persistence.JoinTable;
import javax.persistence.ManyToMany;
import javax.persistence.PostLoad;
import javax.persistence.PrePersist;
import javax.persistence.PreUpdate;
import javax.persistence.Table;
import javax.persistence.Transient;

@Entity
@Table(name = "sala")
public class Sala extends BaseEntity {

	@Column(length = 120, nullable = false)
	private String nome;

	@Column(nullable = false)
	private Integer capacidade;

	@Column(name = "fuso_horario")
	@Convert(converter = ZoneIdConverter.class)
	private ZoneId fuso;

	@Column(name = "hora_abertura")
	private LocalTime abertura;

	@Column(name = "hora_fechamento")
	private LocalTime fechamento;

	
	@Column(name = "dias_funcionamento", nullable = false, length = 60)
	private String diasFuncionamentoTexto;
	
	@Transient
	private Set<DayOfWeek> diasFuncionamento = new HashSet<>();

	@ManyToMany(fetch = FetchType.EAGER)
	@JoinTable(name = "sala_recurso", joinColumns = @JoinColumn(name = "sala_id"), inverseJoinColumns = @JoinColumn(name = "recurso_id"))
	private Set<Recurso> recursos = new HashSet<>();

	public Sala() {

	}

	public Sala(String nome, Integer capacidade, ZoneId fuso, LocalTime abertura, LocalTime fechamento) {
		this.nome = nome;
		this.capacidade = capacidade;
		this.fuso = fuso;
		this.abertura = abertura;
		this.fechamento = fechamento;
	}
	
	@PrePersist
	@PreUpdate
	private void antesDeGravar() {
	    diasFuncionamentoTexto = diasFuncionamento.stream()
	            .map(DayOfWeek::name)
	            .collect(Collectors.joining(","));
	}

	@PostLoad
	private void depoisDeLer() {
	    diasFuncionamento.clear();
	    if (diasFuncionamentoTexto != null && !diasFuncionamentoTexto.isEmpty()) {
	        for (String nome : diasFuncionamentoTexto.split(",")) {
	            diasFuncionamento.add(DayOfWeek.valueOf(nome));
	        }
	    }
	}

	public String getNome() {
		return nome;
	}

	public void setNome(String nome) {
		this.nome = nome;
	}

	public Integer getCapacidade() {
		return capacidade;
	}

	public void setCapacidade(Integer capacidade) {
		this.capacidade = capacidade;
	}

	public Boolean validateCapacidade() {
		return capacidade != null && capacidade > 0;
	}

	public ZoneId getFuso() {
		return fuso;
	}

	public void setFuso(ZoneId fuso) {
		this.fuso = fuso;
	}

	public LocalTime getAbertura() {
		return abertura;
	}

	public void setAbertura(LocalTime abertura) {
		this.abertura = abertura;
	}

	public LocalTime getFechamento() {
		return fechamento;
	}

	public void setFechamento(LocalTime fechamento) {
		this.fechamento = fechamento;
	}

	public boolean validadeAberturaEFechamento() {
		boolean hasValue = abertura != null && fechamento != null;
		return hasValue && fechamento.isAfter(abertura);
	}
	
	public Set<DayOfWeek> getDiasFuncionamento() {
		return diasFuncionamento;
	}

	public void addDiaFuncionamento(DayOfWeek dia) {
		this.diasFuncionamento.add(dia);
	}
	
	public void removeDiaFuncionamento(DayOfWeek dia) {
		this.diasFuncionamento.remove(dia);
	}
	
	public Set<Recurso> getRecursos() {
		return recursos;
	}

	public void addRecurso(Recurso recurso) {
		this.recursos.add(recurso);
	}
	
	public void removeRecuso(Recurso recurso) {
		this.recursos.remove(recurso);
	}

}
