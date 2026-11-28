package museu.teste;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.Comparator;
import java.util.List;

import javax.persistence.EntityManager;
import javax.persistence.EntityManagerFactory;

import museu.dao.DaoGenerico;
import museu.dao.HorarioMuseuDAO;
import museu.dao.PessoaAgendadaDAO;
import museu.modelo.Agendamento;
import museu.modelo.HorarioMuseu;
import museu.modelo.Museu;
import museu.modelo.PessoaAgendada;
import museu.util.JPAUtil;

public class TesteConsultaMuseu {

    public static void main(String[] args) {
    	
    	EntityManagerFactory factory = JPAUtil.criarFabrica();
    	
        try {
        	
            EntityManager manager = factory.createEntityManager();

            try {
                
            	DaoGenerico<Museu> dao = new DaoGenerico<>(manager, Museu.class);
            	List<Museu> museus = dao.listarTodos();

            	museus.sort(Comparator.comparing(Museu::getNome));

            	for (Museu museu : museus) {
            	    System.out.println(museu.getNome() + " - "
            	            + museu.getCapacidadePorHorario() + " vagas por horário");
            	}
            	
            	HorarioMuseuDAO daoHorarios = new HorarioMuseuDAO(manager);
            	
            	PessoaAgendadaDAO daoPessoasAgendadas = new PessoaAgendadaDAO(manager);

            	LocalDate dataConsulta = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.SATURDAY));

            	System.out.println("Ocupação para a data: " + dataConsulta);

            	for (Museu museu : museus) {

            	    System.out.println("\n" + museu.getNome());

            	    List<HorarioMuseu> horarios =
            	            daoHorarios.listarPorMuseu(museu.getId());

            	    System.out.println("Total de horarios: " + horarios.size());

            	    for (HorarioMuseu horario : horarios) {
            	        long ocupadas = daoPessoasAgendadas.contarPorHorarioEData(
            	                horario.getId(), dataConsulta);

            	        System.out.println(horario.getHoraInicio() + " - vagas ocupadas: " + ocupadas);
            	    }
            	}
            	
            	DaoGenerico<Agendamento> daoAgendamentos = new DaoGenerico<>(manager, Agendamento.class);

            	int totalAgendamentos = daoAgendamentos.listarTodos().size();
            	System.out.println("Total de agendamentos: " + totalAgendamentos);
            	
            	DaoGenerico<PessoaAgendada> daoPessoas = new DaoGenerico<>(manager, PessoaAgendada.class);

            	int totalPessoas = daoPessoas.listarTodos().size();
            	System.out.println("Total de pessoas agendadas: " + totalPessoas);

            } finally {
                manager.close();
            }
        } finally {
            factory.close();
        }
    }
    
}//class TesteConsultaMuseu.