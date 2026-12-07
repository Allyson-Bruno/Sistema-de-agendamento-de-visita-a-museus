package museu.dto;

import java.time.LocalDate;
import java.time.LocalTime;

public record DadosVisita(
        Long museuId,
        Long horarioId,
        LocalDate dataVisita,
        LocalTime horaInicio) {

}//record DadosVisita.