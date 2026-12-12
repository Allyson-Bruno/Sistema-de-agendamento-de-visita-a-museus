package museu.dao;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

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

		return manager.createQuery(jpql, Long.class).setParameter("horarioId", horarioId)
				.setParameter("dataVisita", dataVisita).getSingleResult();
	}

	public List<PessoaAgendada> listarPorCodigoConfirmacao(UUID codigo) {
		String jpql = """
				SELECT pa
				FROM PessoaAgendada pa
				JOIN FETCH pa.pessoa
				JOIN FETCH pa.agendamento a
				JOIN FETCH a.horarioMuseu h
				JOIN FETCH h.museu
				WHERE a.codigoConfirmacao = :codigo
				ORDER BY pa.id
				""";

		return manager.createQuery(jpql, PessoaAgendada.class).setParameter("codigo", codigo).getResultList();
	}

}// class PessoaAgendadaDAO.