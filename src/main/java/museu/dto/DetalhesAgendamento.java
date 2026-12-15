package museu.dto;

import java.util.List;
import java.util.UUID;

public record DetalhesAgendamento(UUID codigoConfirmacao, String museu, String data, String horario,
		int quantidadePessoas, List<PessoaAgendadaResposta> pessoas) {

	public static DetalhesAgendamento de(DadosComprovante comprovante) {
		List<PessoaAgendadaResposta> pessoas = comprovante.visitantes().stream()
				.map(visitante -> new PessoaAgendadaResposta(visitante.nome(), visitante.tipoIngresso())).toList();

		return new DetalhesAgendamento(comprovante.codigoConfirmacao(), comprovante.nomeMuseu(),
				comprovante.dataVisita().toString(), comprovante.horaInicio().toString(), comprovante.totalVisitantes(),
				pessoas);
	}
}//record DetalhesAgendamento.