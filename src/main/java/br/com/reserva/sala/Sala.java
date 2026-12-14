package br.com.reserva.sala;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Collections;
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
import javax.persistence.Table;
import javax.persistence.Transient;

import br.com.reserva.comum.BaseEntity;
import br.com.reserva.comum.Intervalo;
import br.com.reserva.comum.LocalTimeConverter;
import br.com.reserva.comum.ZoneIdConverter;
import br.com.reserva.recurso.Recurso;
import br.com.reserva.reserva.Reserva;

@Entity
@Table(name = "sala")
public class Sala extends BaseEntity {

	@Column(length = 120, nullable = false)
	private String nome;

	@Column(nullable = false)
	private Integer capacidade;

	@Column(name = "fuso_horario", nullable = false)
	@Convert(converter = ZoneIdConverter.class)
	private ZoneId fuso;

	// Horário LOCAL da sala: gravado sem conversão de fuso (ver
	// LocalTimeConverter).
	// columnDefinition = "TIME" mantém o hbm2ddl.auto=validate aceitando a coluna.
	@Column(name = "hora_abertura", nullable = false, columnDefinition = "TIME")
	@Convert(converter = LocalTimeConverter.class)
	private LocalTime abertura;

	@Column(name = "hora_fechamento", nullable = false, columnDefinition = "TIME")
	@Convert(converter = LocalTimeConverter.class)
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

	@PostLoad
	private void depoisDeLer() {
		diasFuncionamento.clear();
		if (diasFuncionamentoTexto != null && !diasFuncionamentoTexto.isEmpty()) {
			for (String nome : diasFuncionamentoTexto.split(",")) {
				diasFuncionamento.add(DayOfWeek.valueOf(nome));
			}
		}
	}

	@PrePersist
	private void atualizarTexto() {
		diasFuncionamentoTexto = diasFuncionamento.stream().map(DayOfWeek::name).collect(Collectors.joining(","));
	}

	public Instant instante(LocalDate dia, LocalTime hora) {
		return dia.atTime(hora).atZone(fuso).toInstant();
	}

	public Intervalo intervalo(LocalDate dia, LocalTime inicio, LocalTime fim) {
		return new Intervalo(instante(dia, inicio), instante(dia, fim));
	}

	public Instant inicioDoDia(LocalDate dia) {
		return dia.atStartOfDay(fuso).toInstant();
	}

	public Intervalo dia(LocalDate dia) {
		return new Intervalo(inicioDoDia(dia), inicioDoDia(dia.plusDays(1)));
	}

	public ZonedDateTime local(Instant instante) {
		return instante.atZone(fuso);
	}

	public LocalDate hoje(Clock clock) {
		return LocalDate.now(clock.withZone(fuso));
	}

	public boolean funcionaEm(LocalDate dia) {
		return diasFuncionamento.contains(dia.getDayOfWeek());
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

	public Set<DayOfWeek> getDiasFuncionamento() {
		return Collections.unmodifiableSet(diasFuncionamento);
	}

	public void addDiaFuncionamento(DayOfWeek dia) {
		this.diasFuncionamento.add(dia);
		atualizarTexto();
	}

	public void removeDiaFuncionamento(DayOfWeek dia) {
		this.diasFuncionamento.remove(dia);
		atualizarTexto();
	}
	
	public void limpaDiasDeFuncionamento() {
		this.diasFuncionamento.clear();
	}

	public Set<Recurso> getRecursos() {
		return Collections.unmodifiableSet(recursos);
	}

	public void addRecurso(Recurso recurso) {
		this.recursos.add(recurso);
	}

	public void removeRecurso(Recurso recurso) {
		this.recursos.remove(recurso);
	}

	public void zeraRecursos() {
		this.recursos.clear();
	}
	
	public boolean comporta(Reserva reserva) {
	    ZonedDateTime inicio = local(reserva.getInicioUtc());
	    ZonedDateTime fim = local(reserva.getFimUtc());
	    return funcionaEm(inicio.toLocalDate())
				&& !inicio.toLocalTime().isBefore(
						abertura)
	            && !fim.toLocalTime().isAfter(fechamento)
	            && reserva.getParticipantes() <= capacidade;
	}

}
