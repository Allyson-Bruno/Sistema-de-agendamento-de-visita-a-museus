package museu.validacao;

import java.time.LocalDateTime;

import museu.dto.DadosConfirmacao;
import museu.dto.DadosVisita;

public class ConfirmacaoValidacao {

    public enum ResultadoConfirmacao {

        PERMITIDA,
        VISITA_NAO_SELECIONADA,
        DATA_INVALIDA,
        HORARIO_INICIADO,
        EMAIL_INVALIDO,
        TERMO_NAO_ACEITO,
        GRUPO_VAZIO,
        VAGAS_INSUFICIENTES

    }//enum ResultadoConfirmacao.

    public static boolean emailValido(String email) {

        if (email == null) {
            return false;
        }

        String emailTratado = email.strip();

        if (emailTratado.isBlank() || emailTratado.length() > 254) {
            return false;
        }

        return emailTratado.matches(
            "[A-Za-z0-9_%+-]+(?:\\.[A-Za-z0-9_%+-]+)*@" +
            "[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?" +
            "(?:\\.[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?)+"
        );
    }

    // Método utilizado pela aplicação.
    public static ResultadoConfirmacao verificarConfirmacao(
            DadosVisita visita,
            DadosConfirmacao confirmacao) {

        return verificarConfirmacao(
                visita, confirmacao, LocalDateTime.now());
    }

    // Sobrecarga que permite controlar a data e a hora.
    public static ResultadoConfirmacao verificarConfirmacao(
            DadosVisita visita,
            DadosConfirmacao confirmacao,
            LocalDateTime agora) {

        if (visita == null || visita.museuId() == null ||
                visita.horarioId() == null ||
                visita.dataVisita() == null ||
                visita.horaInicio() == null) {

            return ResultadoConfirmacao.VISITA_NAO_SELECIONADA;
        }

        if (!AgendamentoValidacao.dataAgendamentoValida(
                visita.dataVisita(), agora.toLocalDate())) {

            return ResultadoConfirmacao.DATA_INVALIDA;
        }

        if (!visita.dataVisita().atTime(visita.horaInicio()).isAfter(agora)) {
            return ResultadoConfirmacao.HORARIO_INICIADO;
        }

        if (confirmacao == null || !emailValido(confirmacao.email())) {
            return ResultadoConfirmacao.EMAIL_INVALIDO;
        }

        if (!confirmacao.termoAceito()) {
            return ResultadoConfirmacao.TERMO_NAO_ACEITO;
        }

        if (confirmacao.totalVisitantes() <= 0) {
            return ResultadoConfirmacao.GRUPO_VAZIO;
        }

        if (confirmacao.vagasDisponiveis() == null) {
            return ResultadoConfirmacao.VISITA_NAO_SELECIONADA;
        }

        if (confirmacao.totalVisitantes() > confirmacao.vagasDisponiveis()) {
            return ResultadoConfirmacao.VAGAS_INSUFICIENTES;
        }

        return ResultadoConfirmacao.PERMITIDA;
    }

}//class ConfirmacaoValidacao.