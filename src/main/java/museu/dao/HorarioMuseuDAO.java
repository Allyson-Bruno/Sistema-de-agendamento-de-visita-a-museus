package museu.dao;

import java.util.List;

import javax.persistence.EntityManager;
import javax.persistence.LockModeType;

import museu.modelo.HorarioMuseu;

public class HorarioMuseuDAO extends DaoGenerico<HorarioMuseu> {

    private final EntityManager manager;

    public HorarioMuseuDAO(EntityManager manager) {
        super(manager, HorarioMuseu.class);
        this.manager = manager;
    }

    public List<HorarioMuseu> listarPorMuseu(Long museuId) {

        return manager.createQuery(
                "SELECT h FROM HorarioMuseu h "
                + "WHERE h.museu.id = :museuId "
                + "ORDER BY h.horaInicio",
                HorarioMuseu.class)
                .setParameter("museuId", museuId)
                .getResultList();
    }
    
    /**
     * Busca o horário e solicita um bloqueio de escrita.
     * O bloqueio permanece até o encerramento da transação.
     */
    public HorarioMuseu buscarParaConfirmacao(Long horarioId) {

        return manager.find(
                HorarioMuseu.class,
                horarioId,
                LockModeType.PESSIMISTIC_WRITE);
    }
    
}//class HorarioMuseuDAO.