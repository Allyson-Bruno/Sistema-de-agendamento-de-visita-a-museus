package museu.dto;

import java.io.Serializable;

public record ParticipanteCancelamento(
        Long participacaoId,
        String nome,
        String cpf) implements Serializable {

}//record ParticipanteCancelamento.