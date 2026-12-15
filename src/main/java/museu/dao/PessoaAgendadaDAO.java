package museu.dao;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import javax.persistence.EntityManager;

import museu.dto.ParticipanteCancelamento;
import museu.dto.ResumoAgendamento;
import museu.dto.ResumoDiario;
import museu.dto.VisitanteSessao;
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

	public List<VisitanteSessao> listarVisitantesDaSessao(Long museuId, LocalDate dataVisita, Long horarioId) {

		String consulta = """
				SELECT new museu.dto.VisitanteSessao(
				    pa.id, p.nome, p.cpf, r.compareceu)
				FROM PessoaAgendada pa
				JOIN pa.pessoa p
				JOIN pa.agendamento a
				JOIN a.horarioMuseu h
				LEFT JOIN RegistroComparecimento r ON r.pessoaAgendada = pa
				WHERE h.museu.id = :museuId
				  AND a.dataVisita = :dataVisita
				  AND h.id = :horarioId
				ORDER BY p.nome, pa.id
				""";

		return manager.createQuery(consulta, VisitanteSessao.class).setParameter("museuId", museuId)
				.setParameter("dataVisita", dataVisita).setParameter("horarioId", horarioId).getResultList();
	}

	public ResumoDiario consultarResumoDiario(Long museuId, LocalDate dataVisita) {
		String consulta = """
				SELECT new museu.dto.ResumoDiario(
				    COUNT(DISTINCT a.id),
				    COUNT(pa.id),
				    COUNT(r.id))
				FROM Agendamento a
				JOIN a.horarioMuseu h
				LEFT JOIN PessoaAgendada pa ON pa.agendamento = a
				LEFT JOIN RegistroComparecimento r
				    ON r.pessoaAgendada = pa AND r.compareceu = true
				WHERE h.museu.id = :museuId
				  AND a.dataVisita = :dataVisita
				""";

		return manager.createQuery(consulta, ResumoDiario.class).setParameter("museuId", museuId)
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

	public List<ParticipanteCancelamento> listarParaCancelamento(UUID codigo, String emailResponsavel) {

		String jpql = """
				SELECT new museu.dto.ParticipanteCancelamento(
				    pa.id, p.nome, p.cpf)
				FROM PessoaAgendada pa
				JOIN pa.agendamento a
				JOIN pa.pessoa p
				WHERE a.codigoConfirmacao = :codigo
				  AND a.emailResponsavel = :email
				ORDER BY pa.id
				""";

		return manager.createQuery(jpql, ParticipanteCancelamento.class).setParameter("codigo", codigo)
				.setParameter("email", emailResponsavel).getResultList();
	}

	public List<ResumoAgendamento> listarAgendamentosPorMuseuEData(Long museuId, LocalDate dataVisita) {

		String jpql = """
				SELECT new museu.dto.ResumoAgendamento(
				    a.id, a.dataVisita, h.horaInicio, COUNT(pa.id))
				FROM PessoaAgendada pa
				JOIN pa.agendamento a
				JOIN a.horarioMuseu h
				WHERE h.museu.id = :museuId
				  AND a.dataVisita = :dataVisita
				GROUP BY a.id, a.dataVisita, h.horaInicio
				ORDER BY h.horaInicio, a.id
				""";

		return manager.createQuery(jpql, ResumoAgendamento.class).setParameter("museuId", museuId)
				.setParameter("dataVisita", dataVisita).getResultList();
	}

}// class PessoaAgendadaDAO.