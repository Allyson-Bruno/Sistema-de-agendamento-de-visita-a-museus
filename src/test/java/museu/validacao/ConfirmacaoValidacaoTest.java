package museu.validacao;

import static org.junit.jupiter.api.Assertions.*;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;

import org.junit.jupiter.api.Test;

import museu.dto.DadosConfirmacao;
import museu.dto.DadosVisita;
import museu.validacao.ConfirmacaoValidacao.ResultadoConfirmacao;

public class ConfirmacaoValidacaoTest {

    private static final String EMAIL = "visitante@example.com";

    private static final LocalTime HORARIO = LocalTime.of(10, 0);

    private static final LocalDate DATA_VALIDA = LocalDate.now()
            .with(TemporalAdjusters.next(DayOfWeek.SATURDAY));

    private static final DadosVisita VISITA_VALIDA =
            new DadosVisita(1L, 1L, DATA_VALIDA, HORARIO);

    private static final DadosConfirmacao CONFIRMACAO_VALIDA =
            new DadosConfirmacao(EMAIL, true, 2, 5L);

    // Validação do e-mail.

    @Test
    public void deveAceitarEmailValido() {

        assertTrue(ConfirmacaoValidacao.emailValido(
                "visitante@example.com"));

        assertTrue(ConfirmacaoValidacao.emailValido(
                "allyson.bruno@gmail.com"));

        assertTrue(ConfirmacaoValidacao.emailValido(
                " contato@museu.com.br "));
    }

    @Test
    public void deveRejeitarEmailInvalido() {

        assertFalse(ConfirmacaoValidacao.emailValido(null));
        assertFalse(ConfirmacaoValidacao.emailValido(""));
        assertFalse(ConfirmacaoValidacao.emailValido("   "));
        assertFalse(ConfirmacaoValidacao.emailValido("visitante"));
        assertFalse(ConfirmacaoValidacao.emailValido("teste@"));
        assertFalse(ConfirmacaoValidacao.emailValido("@gmail.com"));
        assertFalse(ConfirmacaoValidacao.emailValido("a..b@gmail.com"));
        assertFalse(ConfirmacaoValidacao.emailValido("teste@gmail"));
    }

    @Test
    public void deveRespeitarLimiteDeCaracteresDoEmail() {

        String email254 = "a".repeat(64) + "@"
                + "b".repeat(63) + "."
                + "c".repeat(63) + "."
                + "d".repeat(61);

        assertTrue(ConfirmacaoValidacao.emailValido(email254));
        assertFalse(ConfirmacaoValidacao.emailValido(email254 + "a"));
    }

    // Validação dos dados da visita.

    @Test
    public void devePermitirConfirmacaoValida() {

        assertEquals(ResultadoConfirmacao.PERMITIDA,
                ConfirmacaoValidacao.verificarConfirmacao(
                        VISITA_VALIDA, CONFIRMACAO_VALIDA));
    }

    @Test
    public void deveRejeitarVisitaNaoSelecionada() {

        DadosVisita visita = new DadosVisita(
                null, null, null, null);

        assertEquals(ResultadoConfirmacao.VISITA_NAO_SELECIONADA,
                ConfirmacaoValidacao.verificarConfirmacao(
                        visita, CONFIRMACAO_VALIDA));
    }

    @Test
    public void deveRejeitarSegundaFeira() {

        LocalDate segunda = LocalDate.now()
                .with(TemporalAdjusters.next(DayOfWeek.MONDAY));

        DadosVisita visita = new DadosVisita(
                1L, 1L, segunda, HORARIO);

        assertEquals(ResultadoConfirmacao.DATA_INVALIDA,
                ConfirmacaoValidacao.verificarConfirmacao(
                        visita, CONFIRMACAO_VALIDA));
    }

    @Test
    public void deveRejeitarDataPassada() {

        LocalDate ontem = LocalDate.now().minusDays(1);

        DadosVisita visita = new DadosVisita(
                1L, 1L, ontem, HORARIO);

        assertEquals(ResultadoConfirmacao.DATA_INVALIDA,
                ConfirmacaoValidacao.verificarConfirmacao(
                        visita, CONFIRMACAO_VALIDA));
    }

    // Validação dos dados da confirmação.

    @Test
    public void deveRejeitarEmailInvalidoNaConfirmacao() {

        DadosConfirmacao confirmacao = new DadosConfirmacao(
                "emailInvalido", true, 2, 5L);

        assertEquals(ResultadoConfirmacao.EMAIL_INVALIDO,
                ConfirmacaoValidacao.verificarConfirmacao(
                        VISITA_VALIDA, confirmacao));
    }

    @Test
    public void deveRejeitarTermoNaoAceito() {

        DadosConfirmacao confirmacao = new DadosConfirmacao(
                EMAIL, false, 2, 5L);

        assertEquals(ResultadoConfirmacao.TERMO_NAO_ACEITO,
                ConfirmacaoValidacao.verificarConfirmacao(
                        VISITA_VALIDA, confirmacao));
    }

    @Test
    public void deveRejeitarGrupoVazio() {

        DadosConfirmacao confirmacao = new DadosConfirmacao(
                EMAIL, true, 0, 5L);

        assertEquals(ResultadoConfirmacao.GRUPO_VAZIO,
                ConfirmacaoValidacao.verificarConfirmacao(
                        VISITA_VALIDA, confirmacao));
    }

    @Test
    public void deveRejeitarVagasInsuficientes() {

        DadosConfirmacao confirmacao = new DadosConfirmacao(
                EMAIL, true, 6, 5L);

        assertEquals(ResultadoConfirmacao.VAGAS_INSUFICIENTES,
                ConfirmacaoValidacao.verificarConfirmacao(
                        VISITA_VALIDA, confirmacao));
    }

    @Test
    public void devePermitirOcupacaoExataDasVagas() {

        DadosConfirmacao confirmacao = new DadosConfirmacao(
                EMAIL, true, 5, 5L);

        assertEquals(ResultadoConfirmacao.PERMITIDA,
                ConfirmacaoValidacao.verificarConfirmacao(
                        VISITA_VALIDA, confirmacao));
    }

    @Test
    public void deveRejeitarAusenciaDeConsultaDeVagas() {

        DadosConfirmacao confirmacao = new DadosConfirmacao(
                EMAIL, true, 2, null);

        assertEquals(ResultadoConfirmacao.VISITA_NAO_SELECIONADA,
                ConfirmacaoValidacao.verificarConfirmacao(
                        VISITA_VALIDA, confirmacao));
    }

    // Validação dos horários com relógio controlado.

    @Test
    public void devePermitirHorarioFuturoNoMesmoDia() {

        LocalDate data = LocalDate.of(2026, 12, 8);
        LocalDateTime agora = data.atTime(9, 59);

        DadosVisita visita = new DadosVisita(
                1L, 1L, data, HORARIO);

        assertEquals(ResultadoConfirmacao.PERMITIDA,
                ConfirmacaoValidacao.verificarConfirmacao(
                        visita, CONFIRMACAO_VALIDA, agora));
    }

    @Test
    public void deveRejeitarHorarioExatamenteNoInicio() {

        LocalDate data = LocalDate.of(2026, 12, 8);
        LocalDateTime agora = data.atTime(10, 0);

        DadosVisita visita = new DadosVisita(
                1L, 1L, data, HORARIO);

        assertEquals(ResultadoConfirmacao.HORARIO_INICIADO,
                ConfirmacaoValidacao.verificarConfirmacao(
                        visita, CONFIRMACAO_VALIDA, agora));
    }

    @Test
    public void deveRejeitarHorarioQueJaComecou() {

        LocalDate data = LocalDate.of(2026, 12, 8);
        LocalDateTime agora = data.atTime(10, 1);

        DadosVisita visita = new DadosVisita(
                1L, 1L, data, HORARIO);

        assertEquals(ResultadoConfirmacao.HORARIO_INICIADO,
                ConfirmacaoValidacao.verificarConfirmacao(
                        visita, CONFIRMACAO_VALIDA, agora));
    }

}//class ConfirmacaoValidacaoTest.