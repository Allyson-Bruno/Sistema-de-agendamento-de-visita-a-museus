package museu.validacao;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import museu.validacao.GrupoValidacao.ResultadoInclusao;

public class GrupoValidacaoTest {

    private static final String CPF_ANA = "52998224725";
    private static final String CPF_BRUNO = "11144477735";

    @Test
    public void devePermitirPrimeiroVisitanteQuandoHaVaga() {
        assertEquals(ResultadoInclusao.PERMITIDA,
                GrupoValidacao.verificarInclusao(CPF_ANA, List.of(), 2L));
    }

    @Test
    public void deveBloquearInclusaoSemConsultaValida() {
        assertEquals(ResultadoInclusao.VISITA_NAO_SELECIONADA,
                GrupoValidacao.verificarInclusao(CPF_ANA, List.of(), null));
    }

    @Test
    public void deveBloquearCpfRepetidoMesmoComMascara() {
        assertEquals(ResultadoInclusao.CPF_REPETIDO,
                GrupoValidacao.verificarInclusao(
                        "529.982.247-25", List.of(CPF_ANA), 2L));
    }

    @Test
    public void devePermitirOcuparAUltimaVaga() {
        assertEquals(ResultadoInclusao.PERMITIDA,
                GrupoValidacao.verificarInclusao(CPF_BRUNO, List.of(CPF_ANA), 2L));
    }

    @Test
    public void deveBloquearQuandoGrupoJaOcupaTodasAsVagas() {
        assertEquals(ResultadoInclusao.SEM_VAGA,
                GrupoValidacao.verificarInclusao(CPF_BRUNO, List.of(CPF_ANA), 1L));
    }

    @Test
    public void deveBloquearPrimeiroVisitanteQuandoHorarioEstaLotado() {
        assertEquals(ResultadoInclusao.SEM_VAGA,
                GrupoValidacao.verificarInclusao(CPF_ANA, List.of(), 0L));
    }
    
}//class GrupoValidacaoTest.