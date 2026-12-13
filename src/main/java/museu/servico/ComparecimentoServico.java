package museu.servico;

import java.time.LocalDate;
import java.util.List;

import javax.enterprise.context.ApplicationScoped;
import javax.inject.Inject;
import javax.persistence.EntityManager;
import javax.persistence.EntityTransaction;
import javax.persistence.LockModeType;

import museu.dao.DaoGenerico;
import museu.dao.PessoaAgendadaDAO;
import museu.dto.UsuarioAutenticado;
import museu.dto.VisitanteSessao;
import museu.modelo.PessoaAgendada;
import museu.modelo.RegistroComparecimento;
import museu.util.JPAProvider;

@ApplicationScoped
public class ComparecimentoServico {

	private JPAProvider provider;

	protected ComparecimentoServico() {
	}

	@Inject
	public ComparecimentoServico(JPAProvider provider) {
		this.provider = provider;
	}

	public List<VisitanteSessao> listarVisitantes(UsuarioAutenticado usuario, Long museuId, LocalDate dataVisita,
			Long horarioId) {

		if (usuario == null) {
			throw new SecurityException("Entre no sistema para consultar os visitantes.");
		}

		if (museuId == null || dataVisita == null || horarioId == null) {
			throw new IllegalArgumentException("Selecione o museu, a data e o horário.");
		}

		if (!usuario.podeAcessarMuseu(museuId)) {
			throw new SecurityException("Você não tem permissão para consultar este museu.");
		}

		EntityManager manager = provider.getEntityManager();

		try {
			PessoaAgendadaDAO dao = new PessoaAgendadaDAO(manager);
			return dao.listarVisitantesDaSessao(museuId, dataVisita, horarioId);
		} finally {
			manager.close();
		}
	}

	public void registrarComparecimento(UsuarioAutenticado usuario, Long participacaoId, boolean compareceu) {

		if (usuario == null || usuario.usuarioId() == null) {
			throw new SecurityException("Entre no sistema para registrar o comparecimento.");
		}

		if (participacaoId == null) {
			throw new IllegalArgumentException("Selecione uma participação.");
		}

		EntityManager manager = provider.getEntityManager();

		try {
			EntityTransaction transacao = manager.getTransaction();

			try {
				transacao.begin();

				PessoaAgendada participacao = manager.find(PessoaAgendada.class, participacaoId,
						LockModeType.PESSIMISTIC_WRITE);

				if (participacao == null) {
					throw new IllegalArgumentException("Participação não encontrada.");
				}

				Long museuId = participacao.getAgendamento().getHorarioMuseu().getMuseu().getId();

				if (!usuario.podeAcessarMuseu(museuId)) {
					throw new SecurityException("Você não tem permissão para registrar o comparecimento neste museu.");
				}

				gravarMarcacao(manager, participacao, compareceu);
				transacao.commit();

			} catch (RuntimeException erro) {
				if (transacao.isActive()) {
					try {
						transacao.rollback();
					} catch (RuntimeException erroRollback) {
						erro.addSuppressed(erroRollback);
					}
				}

				throw erro;
			}
		} finally {
			manager.close();
		}
	}

	private void gravarMarcacao(EntityManager manager, PessoaAgendada participacao, boolean compareceu) {

		List<RegistroComparecimento> registros = manager.createQuery("""
				SELECT r
				FROM RegistroComparecimento r
				WHERE r.pessoaAgendada = :participacao
				""", RegistroComparecimento.class).setParameter("participacao", participacao).getResultList();

		if (registros.isEmpty()) {
			RegistroComparecimento novo = new RegistroComparecimento(participacao, compareceu);

			new DaoGenerico<>(manager, RegistroComparecimento.class).adicionar(novo);
			return;
		}

		RegistroComparecimento existente = registros.get(0);
		existente.alterarComparecimento(compareceu);
	}

}// class ComparecimentoServico