package museu.testes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.UUID;

import javax.persistence.EntityManager;
import javax.persistence.EntityTransaction;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import museu.dao.DaoGenerico;
import museu.dao.PessoaAgendadaDAO;
import museu.dto.VisitanteSessao;
import museu.modelo.Agendamento;
import museu.modelo.HorarioMuseu;
import museu.modelo.Pessoa;
import museu.modelo.PessoaAgendada;
import museu.modelo.RegistroComparecimento;
import museu.modelo.TipoIngresso;
import museu.util.JPAProvider;

public class RegistroComparecimentoIT {

	private JPAProvider provider;

	@BeforeEach
	public void preparar() {
		provider = new JPAProvider();
		provider.inicializar();
	}

	@AfterEach
	public void encerrar() {
		provider.encerrar();
	}

	@Test
	public void deveGravarERecuperarPresencaPelaParticipacao() {
		EntityManager manager = provider.getEntityManager();
		EntityTransaction transacao = manager.getTransaction();

		try {
			transacao.begin();

			PessoaAgendada participacao = criarParticipacao(manager);
			RegistroComparecimento registro = new RegistroComparecimento(participacao, true);
			new DaoGenerico<>(manager, RegistroComparecimento.class).adicionar(registro);

			manager.flush();
			Long participacaoId = participacao.getId();
			Long registroId = registro.getId();
			manager.clear();

			RegistroComparecimento encontrado = manager.createQuery("""
					SELECT r
					FROM RegistroComparecimento r
					WHERE r.pessoaAgendada.id = :participacaoId
					""", RegistroComparecimento.class).setParameter("participacaoId", participacaoId).getSingleResult();

			assertEquals(registroId, encontrado.getId());
			assertEquals(participacaoId, encontrado.getPessoaAgendada().getId());
			assertTrue(encontrado.isCompareceu());
		} finally {
			try {
				if (transacao.isActive()) {
					transacao.rollback();
				}
			} finally {
				manager.close();
			}
		}
	}

	private PessoaAgendada criarParticipacao(EntityManager manager) {
		HorarioMuseu horario = manager.createQuery("""
				SELECT h
				FROM HorarioMuseu h
				WHERE h.museu.nome = :museu
				  AND h.horaInicio = :hora
				""", HorarioMuseu.class).setParameter("museu", "Museu da Loucura")
				.setParameter("hora", LocalTime.of(10, 0)).getSingleResult();

		LocalDate dataVisita = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.SATURDAY));

		Agendamento agendamento = new Agendamento(horario, dataVisita, "teste@example.com", true, UUID.randomUUID());
		new DaoGenerico<>(manager, Agendamento.class).adicionar(agendamento);

		String cpf = "52998224725";
		Pessoa pessoa = manager.find(Pessoa.class, cpf);

		if (pessoa == null) {
			pessoa = new Pessoa(cpf, "Ana");
			new DaoGenerico<>(manager, Pessoa.class).adicionar(pessoa);
		}

		PessoaAgendada participacao = new PessoaAgendada(agendamento, pessoa, TipoIngresso.INTEIRO);
		new DaoGenerico<>(manager, PessoaAgendada.class).adicionar(participacao);

		return participacao;
	}

	@Test
	public void deveListarParticipacoesComPresencaMarcadaEPendenteNaMesmaSessao() {
		EntityManager manager = provider.getEntityManager();
		EntityTransaction transacao = manager.getTransaction();

		try {
			transacao.begin();

			PessoaAgendada primeira = criarParticipacao(manager);
			PessoaAgendada segunda = criarParticipacao(manager);

			RegistroComparecimento presenca = new RegistroComparecimento(primeira, true);
			new DaoGenerico<>(manager, RegistroComparecimento.class).adicionar(presenca);

			Agendamento agendamento = primeira.getAgendamento();
			HorarioMuseu horario = agendamento.getHorarioMuseu();

			Long museuId = horario.getMuseu().getId();
			Long horarioId = horario.getId();
			LocalDate dataVisita = agendamento.getDataVisita();

			manager.flush();
			Long primeiraId = primeira.getId();
			Long segundaId = segunda.getId();
			manager.clear();

			PessoaAgendadaDAO dao = new PessoaAgendadaDAO(manager);
			List<VisitanteSessao> visitantes = dao.listarVisitantesDaSessao(museuId, dataVisita, horarioId);

			VisitanteSessao marcada = visitantes.stream()
					.filter(visitante -> primeiraId.equals(visitante.participacaoId())).findFirst()
					.orElseThrow(() -> new AssertionError("A participação marcada deveria aparecer."));

			VisitanteSessao pendente = visitantes.stream()
					.filter(visitante -> segundaId.equals(visitante.participacaoId())).findFirst()
					.orElseThrow(() -> new AssertionError("A participação pendente deveria aparecer."));

			assertEquals(Boolean.TRUE, marcada.compareceu());
			assertNull(pendente.compareceu());
		} finally {
			try {
				if (transacao.isActive()) {
					transacao.rollback();
				}
			} finally {
				manager.close();
			}
		}
	}

}// class RegistroComparecimentoIT.