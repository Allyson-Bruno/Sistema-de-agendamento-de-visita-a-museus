package museu.dto;

import java.io.Serializable;

public record ResumoDiario(
        Long totalAgendamentos,
        Long visitantesPrevistos,
        Long visitantesPresentes) implements Serializable {

}//public record.