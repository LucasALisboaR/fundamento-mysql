package br.com.reserva.reserva;

public enum StatusReserva {
	CONFIRMADA, EM_USO, CONCLUIDA, CANCELADA, NAO_COMPARECEU;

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
