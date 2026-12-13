package br.com.reserva.reserva;

import java.util.List;

public enum StatusReserva {
	CONFIRMADA("Confirmada"), EM_USO("Em uso"), CONCLUIDA("Concluída"), CANCELADA("Cancelada"),
	NAO_COMPARECEU("Não compareceu");

	/** RN10: reservas nestes estados deixam de bloquear o horário. */
	public static final List<StatusReserva> QUE_LIBERAM_HORARIO = List.of(CANCELADA, NAO_COMPARECEU);

	private final String descricao;

	StatusReserva(String descricao) {
		this.descricao = descricao;
	}

	/** Texto para a tela. */
	public String getDescricao() {
		return descricao;
	}

	public boolean ocupaHorario() {
		return !QUE_LIBERAM_HORARIO.contains(this);
	}

	/** RN08: única tabela de transições aceitas. */

	public boolean podeIrPara(StatusReserva destino) {
		return switch (this) {
		case CONFIRMADA ->
			destino == EM_USO ||
			destino == CANCELADA ||
			destino == NAO_COMPARECEU;
		case EM_USO -> destino == CONCLUIDA;
		case CONCLUIDA, CANCELADA, NAO_COMPARECEU -> false;
		};
	}
}
