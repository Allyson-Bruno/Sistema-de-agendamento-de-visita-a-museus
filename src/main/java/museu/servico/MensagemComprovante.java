package museu.servico;

import java.time.format.DateTimeFormatter;

import museu.dto.DadosComprovante;
import museu.dto.DadosVisitante;

public class MensagemComprovante {

	private static final DateTimeFormatter FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

	private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm");

	public String assunto() {
		return "Confirmação de agendamento de visita";
	}

	public String montarCorpo(DadosComprovante comprovante) {
		StringBuilder texto = new StringBuilder();

		texto.append("Sua visita foi confirmada.\n\n");
		texto.append("Museu: ").append(comprovante.nomeMuseu()).append('\n');
		texto.append("Data: ").append(comprovante.dataVisita().format(FORMATO_DATA)).append('\n');
		texto.append("Horário: ").append(comprovante.horaInicio().format(FORMATO_HORA)).append('\n');
		texto.append("Quantidade de pessoas: ").append(comprovante.totalVisitantes()).append('\n');

		texto.append("\nVisitantes:\n");

		for (DadosVisitante visitante : comprovante.visitantes()) {
			texto.append("- ").append(visitante.nome()).append(" | CPF: ").append(visitante.cpf()).append('\n');
		}

		texto.append("\nCódigo de confirmação: ").append(comprovante.codigoConfirmacao());

		return texto.toString();
	}

	public String assuntoCancelamento(DadosComprovante resultado) {
		if (resultado.visitantes().isEmpty()) {
			return "Agendamento Cancelado";
		}

		return "Agendamento Alterado";
	}

	public String montarCorpoCancelamento(DadosComprovante resultado) {
		StringBuilder texto = new StringBuilder();

		texto.append(assuntoCancelamento(resultado)).append("\n\n");
		texto.append("Museu: ").append(resultado.nomeMuseu()).append('\n');
		texto.append("Data: ").append(resultado.dataVisita().format(FORMATO_DATA)).append('\n');
		texto.append("Horário: ").append(resultado.horaInicio().format(FORMATO_HORA));

		if (resultado.visitantes().isEmpty()) {
			return texto.toString();
		}

		texto.append("\n\nVisitantes que permanecem no agendamento:\n");

		for (DadosVisitante visitante : resultado.visitantes()) {
			texto.append("- ").append(visitante.nome()).append(" | CPF: ").append(visitante.cpf()).append('\n');
		}

		texto.append("\nCódigo de confirmação: ").append(resultado.codigoConfirmacao());

		return texto.toString();
	}

}// class MensagemComprovante.