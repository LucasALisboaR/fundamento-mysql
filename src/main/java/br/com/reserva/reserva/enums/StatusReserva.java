package br.com.reserva.reserva.enums;

import java.util.List;

public enum StatusReserva {
	CONFIRMADA("Confirmada"), EM_USO("Em uso"), CONCLUIDA("Concluída"), CANCELADA("Cancelada"),
	NAO_COMPARECEU("Não compareceu");

	public static final List<StatusReserva> QUE_LIBERAM_HORARIO = List.of(CANCELADA, NAO_COMPARECEU);

	private final String descricao;

	StatusReserva(String descricao) {
		this.descricao = descricao;
	}

	public String getDescricao() {
		return descricao;
	}

	public boolean ocupaHorario() {
		return !QUE_LIBERAM_HORARIO.contains(this);
	}

	public boolean podeIrPara(StatusReserva destino) {
		return switch (this) {
		case CONFIRMADA -> destino == EM_USO || destino == CANCELADA || destino == NAO_COMPARECEU;
		case EM_USO -> destino == CONCLUIDA;
		case CONCLUIDA, CANCELADA, NAO_COMPARECEU -> false;
		};
	}
}
