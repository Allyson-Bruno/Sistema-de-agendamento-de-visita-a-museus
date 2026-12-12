package museu.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

public record DadosComprovante(UUID codigoConfirmacao, String emailResponsavel, String nomeMuseu, LocalDate dataVisita,
		LocalTime horaInicio, List<DadosVisitante> visitantes) {

	public DadosComprovante {
		visitantes = List.copyOf(visitantes);
	}

	public int totalVisitantes() {
		return visitantes.size();
	}
	
}//record DadosComprovante.