package museu.servico;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import museu.dto.DadosVisitante;
import museu.modelo.TipoIngresso;
import museu.servico.AgendamentoServico.ResultadoGrupo;

public class AgendamentoServicoTest {

    private final AgendamentoServico servico =
            new AgendamentoServico();

    private static final DadosVisitante ANA =
            new DadosVisitante(
                    "Ana", "52998224725", TipoIngresso.INTEIRO);

    private static final DadosVisitante BRUNO =
            new DadosVisitante(
                    "Bruno", "11144477735", TipoIngresso.MEIA_ENTRADA);

    @Test
    public void deveAceitarGrupoValido() {

        assertEquals(ResultadoGrupo.VALIDO,
                servico.validarGrupo(List.of(ANA, BRUNO)));
    }

    @Test
    public void deveAceitarGrupoComUmaPessoa() {

        assertEquals(ResultadoGrupo.VALIDO,
                servico.validarGrupo(List.of(ANA)));
    }

    @Test
    public void deveRejeitarGrupoVazio() {

        assertEquals(ResultadoGrupo.GRUPO_VAZIO,
                servico.validarGrupo(List.of()));
    }

    @Test
    public void deveRejeitarGrupoNulo() {

        assertEquals(ResultadoGrupo.GRUPO_VAZIO,
                servico.validarGrupo(null));
    }

    @Test
    public void deveRejeitarNomeInvalido() {

        DadosVisitante visitante = new DadosVisitante(
                "   ", "52998224725", TipoIngresso.INTEIRO);

        assertEquals(ResultadoGrupo.NOME_INVALIDO,
                servico.validarGrupo(List.of(visitante)));
    }

    @Test
    public void deveRejeitarCpfInvalido() {

        DadosVisitante visitante = new DadosVisitante(
                "Carlos", "11111111111", TipoIngresso.INTEIRO);

        assertEquals(ResultadoGrupo.CPF_INVALIDO,
                servico.validarGrupo(List.of(visitante)));
    }

    @Test
    public void deveRejeitarCpfRepetido() {

        assertEquals(ResultadoGrupo.CPF_REPETIDO,
                servico.validarGrupo(List.of(ANA, ANA)));
    }

    @Test
    public void deveRejeitarCpfRepetidoComPontuacao() {

        DadosVisitante visitante = new DadosVisitante(
                "Carlos", "529.982.247-25", TipoIngresso.INTEIRO);

        assertEquals(ResultadoGrupo.CPF_REPETIDO,
                servico.validarGrupo(List.of(ANA, visitante)));
    }

    @Test
    public void deveRejeitarIngressoNulo() {

        DadosVisitante visitante = new DadosVisitante(
                "Carlos", "52998224725", null);

        assertEquals(ResultadoGrupo.INGRESSO_INVALIDO,
                servico.validarGrupo(List.of(visitante)));
    }

}//class AgendamentoServicoTest.