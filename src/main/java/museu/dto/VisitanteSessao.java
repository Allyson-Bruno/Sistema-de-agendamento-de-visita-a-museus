package museu.dto;

import java.io.Serializable;

public record VisitanteSessao(
        Long participacaoId,
        String nome,
        String cpf,
        Boolean compareceu) implements Serializable {

}//record VisitanteSessao.