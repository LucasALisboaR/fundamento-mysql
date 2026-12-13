package br.com.reserva.comum.web;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

import br.com.reserva.comum.RegraNegocioException;

public final class Parametros {

	private Parametros() {
	}

	public static boolean vazio(String texto) {
		return texto == null || texto.isBlank();
	}

	public static String textoObrigatorio(String texto, String mensagem) {
		if (vazio(texto)) {
			throw new RegraNegocioException(mensagem);
		}
		return texto.trim();
	}

	public static Long id(String texto, String mensagem) {
		try {
			return Long.valueOf(texto.trim());
		} catch (NumberFormatException | NullPointerException e) {
			throw new RegraNegocioException(mensagem);
		}
	}

	public static Integer inteiroOpcional(String texto, String mensagem) {
		if (vazio(texto)) {
			return null;
		}
		try {
			return Integer.valueOf(texto.trim());
		} catch (NumberFormatException e) {
			throw new RegraNegocioException(mensagem);
		}
	}

	public static LocalDate dataOpcional(String texto) {
		if (vazio(texto)) {
			return null;
		}
		try {
			return LocalDate.parse(texto.trim());
		} catch (DateTimeParseException e) {
			throw new RegraNegocioException("Data inválida.");
		}
	}

	public static LocalTime horaOpcional(String texto) {
		if (vazio(texto)) {
			return null;
		}
		try {
			return LocalTime.parse(texto.trim());
		} catch (DateTimeParseException e) {
			throw new RegraNegocioException("Horário inválido.");
		}
	}

	public static LocalDateTime dataHoraOpcional(String texto) {
		if (vazio(texto)) {
			return null;
		}
		try {
			return LocalDateTime.parse(texto.trim());
		} catch (DateTimeParseException e) {
			throw new RegraNegocioException("Data e hora inválidas.");
		}
	}

	/** Data opcional que, se vier quebrada, vira o padrão (links da agenda, sem mensagem de erro). */
	public static LocalDate dataOuPadrao(String texto, LocalDate padrao) {
		try {
			return vazio(texto) ? padrao : LocalDate.parse(texto.trim());
		} catch (DateTimeParseException e) {
			return padrao;
		}
	}

	/** Id opcional que, se vier quebrado, vira null. */
	public static Long idOuNulo(String texto) {
		try {
			return vazio(texto) ? null : Long.valueOf(texto.trim());
		} catch (NumberFormatException e) {
			return null;
		}
	}

	public static <T> T obrigatorio(T valor, String mensagem) {
		if (valor == null) {
			throw new RegraNegocioException(mensagem);
		}
		return valor;
	}

	public static Set<Long> ids(String[] valores, String mensagem) {
		Set<Long> ids = new HashSet<>();
		if (valores != null) {
			for (String valor : valores) {
				ids.add(id(valor, mensagem));
			}
		}
		return ids;
	}

	public static Set<DayOfWeek> diasDaSemana(String[] valores) {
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
