package museu.dto;

import java.time.LocalTime;

public record MuseuComHorarios(Long id, String nome, int capacidadePorHorario, String horarioInicio,
		String horarioFim) {

	public MuseuComHorarios(Long id, String nome, int capacidadePorHorario, LocalTime inicio, LocalTime fim) {
		this(id, nome, capacidadePorHorario, inicio == null ? null : inicio.toString(),
				fim == null ? null : fim.toString());
	}

}//record MuseuComHorarios.