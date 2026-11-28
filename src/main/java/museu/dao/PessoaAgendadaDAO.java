package museu.dao;

import java.time.LocalDate;

import javax.persistence.EntityManager;

import museu.modelo.PessoaAgendada;

public class PessoaAgendadaDAO extends DaoGenerico<PessoaAgendada> {

    private final EntityManager manager;

    public PessoaAgendadaDAO(EntityManager manager) {
        super(manager, PessoaAgendada.class);
        this.manager = manager;
    }

    public long contarPorHorarioEData(Long horarioId, LocalDate dataVisita) {
        String jpql = """
                SELECT COUNT(p)
                FROM PessoaAgendada p
                JOIN p.agendamento a
                WHERE a.horarioMuseu.id = :horarioId
                  AND a.dataVisita = :dataVisita
                """;

        return manager.createQuery(jpql, Long.class)
                .setParameter("horarioId", horarioId)
                .setParameter("dataVisita", dataVisita)
                .getSingleResult();
    }
    
}//class PessoaAgendadaDAO.