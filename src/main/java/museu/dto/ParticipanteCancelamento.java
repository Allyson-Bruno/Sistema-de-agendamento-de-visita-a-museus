package museu.dto;

import java.io.Serializable;

public record ParticipanteCancelamento(Long participacaoId, String nome, String cpf) implements Serializable {

	public String cpfMascarado() {
		if (cpf == null || !cpf.matches("[0-9]{11}")) {
			return "***.***.***-**";
		}

		return "***.***.*" + cpf.substring(7, 9) + "-" + cpf.substring(9);
	}
	
}//record ParticipanteCancelamento.