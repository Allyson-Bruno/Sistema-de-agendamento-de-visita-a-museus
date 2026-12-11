package museu.validacao;

import java.time.DayOfWeek;
import java.time.LocalDate;

public class AgendamentoValidacao {
	
	/*
	 * A data deve ser informada.
	 * A data não pode estar no passado.
	 * O museu não funciona às segundas-feiras.
	 * Agendamentos para o dia atual são permitidos, desde que o horário escolhido ainda seja válido.
	 */

	public static boolean dataAgendamentoValida(LocalDate data) {
	    return dataAgendamentoValida(data, LocalDate.now());
	}

	public static boolean dataAgendamentoValida(LocalDate data, LocalDate hoje) {

	    if (data == null || data.isBefore(hoje)) {
	        return false;
	    }

	    return data.getDayOfWeek() != DayOfWeek.MONDAY;
	}
    
    public static long calcularVagasDisponiveis(int capacidadePorHorario, long pessoasAgendadas) {
    		long vagasDisponiveis = capacidadePorHorario - pessoasAgendadas;
    		//A função Math.max(a, b) compara dois valores e retorna o maior deles.
    		return Math.max(0L, vagasDisponiveis);
    	}

}//class AgendamentoValidacao.