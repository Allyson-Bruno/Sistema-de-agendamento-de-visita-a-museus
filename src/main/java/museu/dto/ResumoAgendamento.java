package museu.dto;

import java.time.LocalDate;
import java.time.LocalTime;

public record ResumoAgendamento(
        Long id,
        String data,
        String horario,
        Long quantidadePessoas) {

    public ResumoAgendamento(Long id, LocalDate data, LocalTime horario,
                             Long quantidadePessoas) {
        this(id, data.toString(), horario.toString(), quantidadePessoas);
    }
    
}//record ResumoAgendamento.