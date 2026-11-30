package museu.validacao;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import museu.modelo.TipoIngresso;

public class PessoaAgendadaValidacaoTest {

    @Test
    void deveAceitarNomePreenchidoEAte120Caracteres() {
        assertTrue(PessoaAgendadaValidacao.nomeValido("  Ana Júlia  "));
        assertTrue(PessoaAgendadaValidacao.nomeValido("A".repeat(120)));
    }

    @Test
    void deveRejeitarNomeAusenteOuAcimaDoLimite() {
        assertFalse(PessoaAgendadaValidacao.nomeValido(null));
        assertFalse(PessoaAgendadaValidacao.nomeValido(""));
        assertFalse(PessoaAgendadaValidacao.nomeValido("   "));
        assertFalse(PessoaAgendadaValidacao.nomeValido("A".repeat(121)));
    }

    @Test
    void deveAceitarOMesmoCpfComESemPontuacao() {
        String semMascara = "52998224725";
        String comMascara = "529.982.247-25";

        assertTrue(PessoaAgendadaValidacao.cpfValido(semMascara));
        assertTrue(PessoaAgendadaValidacao.cpfValido(comMascara));
        assertEquals(semMascara, PessoaAgendadaValidacao.normalizarCpf(semMascara));
        assertEquals(semMascara, PessoaAgendadaValidacao.normalizarCpf(comMascara));
    }

    @Test
    void deveRejeitarCpfAusenteOuComFormatoIncorreto() {
        assertFalse(PessoaAgendadaValidacao.cpfValido(null));
        assertFalse(PessoaAgendadaValidacao.cpfValido(""));
        assertFalse(PessoaAgendadaValidacao.cpfValido("5299822472"));
        assertFalse(PessoaAgendadaValidacao.cpfValido("529a98224725"));
        assertFalse(PessoaAgendadaValidacao.cpfValido("529-982-247.25"));
    }

    @Test
    void deveRejeitarCpfComTodosOsDigitosIguais() {
        assertFalse(PessoaAgendadaValidacao.cpfValido("00000000000"));
        assertFalse(PessoaAgendadaValidacao.cpfValido("111.111.111-11"));
    }

    @Test
    void deveRejeitarErroEmQualquerDigitoVerificador() {
        assertFalse(PessoaAgendadaValidacao.cpfValido("52998224716"));
        assertFalse(PessoaAgendadaValidacao.cpfValido("52998224724"));
    }

    @Test
    void deveExigirSelecaoDeUmTipoDeIngresso() {
        assertFalse(PessoaAgendadaValidacao.tipoIngressoValido(null));

        for (TipoIngresso tipo : TipoIngresso.values()) {
            assertTrue(PessoaAgendadaValidacao.tipoIngressoValido(tipo));
        }
    }
    
}//class PessoaAgendadaValidacaoTest.