package museu.validacao;

import java.util.List;

public class GrupoValidacao {

    public enum ResultadoInclusao {
        PERMITIDA,
        VISITA_NAO_SELECIONADA,
        CPF_REPETIDO,
        SEM_VAGA
    }

    public static ResultadoInclusao verificarInclusao(
            String cpfVisitante, List<String> cpfsDoGrupo, Long vagasDisponiveis) {

        if (vagasDisponiveis == null) {
            return ResultadoInclusao.VISITA_NAO_SELECIONADA;
        }

        String cpfNormalizado = PessoaAgendadaValidacao.normalizarCpf(cpfVisitante);

        if (cpfsDoGrupo.contains(cpfNormalizado)) {
            return ResultadoInclusao.CPF_REPETIDO;
        }

        if (cpfsDoGrupo.size() >= vagasDisponiveis) {
            return ResultadoInclusao.SEM_VAGA;
        }

        return ResultadoInclusao.PERMITIDA;
    }
    
}//class GrupoValidacao.