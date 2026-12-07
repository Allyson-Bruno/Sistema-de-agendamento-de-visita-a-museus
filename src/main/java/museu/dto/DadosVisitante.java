package museu.dto;

import java.io.Serializable;

import museu.modelo.TipoIngresso;

public record DadosVisitante(String nome, String cpf, TipoIngresso tipoIngresso) implements Serializable {

    private static final long serialVersionUID = 1L;

    public String getNome() {
        return nome;
    }

    public String getCpf() {
        return cpf;
    }

    public TipoIngresso getTipoIngresso() {
        return tipoIngresso;
    }

}//record DadosVisitante.