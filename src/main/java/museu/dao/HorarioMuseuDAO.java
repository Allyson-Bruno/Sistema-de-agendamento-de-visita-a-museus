package museu.dao;

import java.util.List;

import javax.persistence.EntityManager;
import javax.persistence.LockModeType;

import museu.dto.MuseuComHorarios;
import museu.modelo.HorarioMuseu;

public class HorarioMuseuDAO extends DaoGenerico<HorarioMuseu> {

	private final EntityManager manager;

	public HorarioMuseuDAO(EntityManager manager) {
		super(manager, HorarioMuseu.class);
		this.manager = manager;
	}

	public List<HorarioMuseu> listarPorMuseu(Long museuId) {

		return manager
				.createQuery("SELECT h FROM HorarioMuseu h " + "WHERE h.museu.id = :museuId " + "ORDER BY h.horaInicio",
						HorarioMuseu.class)
				.setParameter("museuId", museuId).getResultList();
	}

	/**
	 * Busca o horário e solicita um bloqueio de escrita. O bloqueio permanece até o
	 * encerramento da transação.
	 */
	public HorarioMuseu buscarParaConfirmacao(Long horarioId) {

		return manager.find(HorarioMuseu.class, horarioId, LockModeType.PESSIMISTIC_WRITE);
	}

	public List<MuseuComHorarios> listarMuseusComHorarios() {
		String jpql = """
				SELECT new museu.dto.MuseuComHorarios(
				    m.id, m.nome, m.capacidadePorHorario,
				    MIN(h.horaInicio), MAX(h.horaInicio))
				FROM Museu m
				LEFT JOIN HorarioMuseu h ON h.museu = m
				GROUP BY m.id, m.nome, m.capacidadePorHorario
				ORDER BY m.id
				""";

		return manager.createQuery(jpql, MuseuComHorarios.class).getResultList();
	}

}// class HorarioMuseuDAO.