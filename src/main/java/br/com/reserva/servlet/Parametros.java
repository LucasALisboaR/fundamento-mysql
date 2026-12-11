package br.com.reserva.servlet;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

import br.com.reserva.service.RegraNegocioException;

final class Parametros {

	private Parametros() {
	}

	static boolean vazio(String texto) {
		return texto == null || texto.isBlank();
	}

	static String textoObrigatorio(String texto, String mensagem) {
		if (vazio(texto)) {
			throw new RegraNegocioException(mensagem);
		}
		return texto.trim();
	}

	static Long id(String texto, String mensagem) {
		try {
			return Long.valueOf(texto.trim());
		} catch (NumberFormatException | NullPointerException e) {
			throw new RegraNegocioException(mensagem);
		}
	}

	static Integer inteiroOpcional(String texto, String mensagem) {
		if (vazio(texto)) {
			return null;
		}
		try {
			return Integer.valueOf(texto.trim());
		} catch (NumberFormatException e) {
			throw new RegraNegocioException(mensagem);
		}
	}

	static LocalDate dataOpcional(String texto) {
		if (vazio(texto)) {
			return null;
		}
		try {
			return LocalDate.parse(texto.trim());
		} catch (DateTimeParseException e) {
			throw new RegraNegocioException("Data inválida.");
		}
	}

	static LocalTime horaOpcional(String texto) {
		if (vazio(texto)) {
			return null;
		}
		try {
			return LocalTime.parse(texto.trim());
		} catch (DateTimeParseException e) {
			throw new RegraNegocioException("Horário inválido.");
		}
	}

	static LocalDateTime dataHoraOpcional(String texto) {
		if (vazio(texto)) {
			return null;
		}
		try {
			return LocalDateTime.parse(texto.trim());
		} catch (DateTimeParseException e) {
			throw new RegraNegocioException("Data e hora inválidas.");
		}
	}

	static <T> T obrigatorio(T valor, String mensagem) {
		if (valor == null) {
			throw new RegraNegocioException(mensagem);
		}
		return valor;
	}

	static Set<Long> ids(String[] valores, String mensagem) {
		Set<Long> ids = new HashSet<>();
		if (valores != null) {
			for (String valor : valores) {
				ids.add(id(valor, mensagem));
			}
		}
		return ids;
	}

	static Set<DayOfWeek> diasDaSemana(String[] valores) {
		Set<DayOfWeek> dias = EnumSet.noneOf(DayOfWeek.class);
		if (valores != null) {
			for (String valor : valores) {
				try {
					dias.add(DayOfWeek.valueOf(valor));
				} catch (IllegalArgumentException e) {
					throw new RegraNegocioException("Dia da semana inválido.");
				}
			}
		}
		return dias;
	}
}
