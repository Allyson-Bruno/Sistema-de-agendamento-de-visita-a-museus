package museu.servico;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import javax.enterprise.context.ApplicationScoped;
import javax.inject.Inject;
import javax.persistence.EntityManager;
import javax.persistence.EntityTransaction;
import javax.persistence.LockModeType;

import museu.dao.DaoGenerico;
import museu.dao.HorarioMuseuDAO;
import museu.dao.PessoaAgendadaDAO;
import museu.dto.DadosComprovante;
import museu.dto.DadosConfirmacao;
import museu.dto.DadosVisita;
import museu.dto.DadosVisitante;
import museu.dto.ParticipanteCancelamento;
import museu.dto.ResumoAgendamento;
import museu.modelo.Agendamento;
import museu.modelo.HorarioMuseu;
import museu.modelo.Pessoa;
import museu.modelo.PessoaAgendada;
import museu.util.JPAProvider;
import museu.validacao.AgendamentoValidacao;
import museu.validacao.ConfirmacaoValidacao;
import museu.validacao.ConfirmacaoValidacao.ResultadoConfirmacao;
import museu.validacao.PessoaAgendadaValidacao;

@ApplicationScoped
public class AgendamentoServico {

	private JPAProvider provider;

	public AgendamentoServico() {
	}

	@Inject
	public AgendamentoServico(JPAProvider provider) {
		this.provider = provider;
	}

	public enum ResultadoGrupo {

		VALIDO, GRUPO_VAZIO, NOME_INVALIDO, CPF_INVALIDO, CPF_REPETIDO, INGRESSO_INVALIDO

	}// enum ResultadoGrupo.

	public ResultadoGrupo validarGrupo(List<DadosVisitante> visitantes) {

		if (visitantes == null || visitantes.isEmpty()) {
			return ResultadoGrupo.GRUPO_VAZIO;
		}

		Set<String> cpfs = new HashSet<>();

		for (DadosVisitante visitante : visitantes) {

			if (visitante == null || !PessoaAgendadaValidacao.nomeValido(visitante.nome())) {

				return ResultadoGrupo.NOME_INVALIDO;
			}

			if (!PessoaAgendadaValidacao.cpfValido(visitante.cpf())) {
				return ResultadoGrupo.CPF_INVALIDO;
			}

			String cpf = PessoaAgendadaValidacao.normalizarCpf(visitante.cpf());

			if (!cpfs.add(cpf)) {
				return ResultadoGrupo.CPF_REPETIDO;
			}

			if (!PessoaAgendadaValidacao.tipoIngressoValido(visitante.tipoIngresso())) {

				return ResultadoGrupo.INGRESSO_INVALIDO;
			}
		}

		return ResultadoGrupo.VALIDO;
	}

	public UUID confirmarAgendamento(DadosVisita visita, DadosConfirmacao confirmacao, List<DadosVisitante> visitantes,
			UUID codigoConfirmacao) {

		List<DadosVisitante> grupo = visitantes == null ? List.of() : new ArrayList<>(visitantes);

		ResultadoGrupo resultadoGrupo = validarGrupo(grupo);

		if (resultadoGrupo != ResultadoGrupo.VALIDO) {
			throw new IllegalArgumentException(resultadoGrupo.name());
		}

		if (visita == null || visita.museuId() == null || visita.horarioId() == null || visita.dataVisita() == null
				|| visita.horaInicio() == null) {

			throw new IllegalArgumentException("Selecione os dados da visita.");
		}

		if (confirmacao == null || codigoConfirmacao == null) {
			throw new IllegalArgumentException("Dados de confirmação incompletos.");
		}

		EntityManager manager = provider.getEntityManager();

		try {

			EntityTransaction transacao = manager.getTransaction();

			try {

				transacao.begin();

				HorarioMuseuDAO horarioDAO = new HorarioMuseuDAO(manager);

				HorarioMuseu horario = horarioDAO.buscarParaConfirmacao(visita.horarioId());

				if (horario == null || !horario.getMuseu().getId().equals(visita.museuId())
						|| !horario.getHoraInicio().equals(visita.horaInicio())) {

					throw new IllegalArgumentException("Horário inválido para esta visita.");
				}

				List<Agendamento> existentes = manager.createQuery("""
						SELECT a
						FROM Agendamento a
						WHERE a.codigoConfirmacao = :codigo
						""", Agendamento.class).setParameter("codigo", codigoConfirmacao).getResultList();

				if (!existentes.isEmpty()) {
					Agendamento existente = existentes.get(0);

					if (!mesmosDadosDaReserva(existente, visita, confirmacao)
							|| !mesmosVisitantes(manager, existente.getId(), grupo)) {
						throw new IllegalArgumentException("Este código já pertence a outra solicitação de reserva.");
					}

					transacao.commit();
					return existente.getCodigoConfirmacao();
				}

				PessoaAgendadaDAO pessoaDAO = new PessoaAgendadaDAO(manager);

				long ocupadas = pessoaDAO.contarPorHorarioEData(horario.getId(), visita.dataVisita());

				long disponiveis = AgendamentoValidacao
						.calcularVagasDisponiveis(horario.getMuseu().getCapacidadePorHorario(), ocupadas);

				DadosConfirmacao dadosAtualizados = new DadosConfirmacao(confirmacao.email(), confirmacao.termoAceito(),
						grupo.size(), disponiveis);

				ResultadoConfirmacao resultado = ConfirmacaoValidacao.verificarConfirmacao(visita, dadosAtualizados);

				if (resultado != ResultadoConfirmacao.PERMITIDA) {
					throw new IllegalArgumentException(resultado.name());
				}

				Agendamento agendamento = new Agendamento(horario, visita.dataVisita(), confirmacao.email(),
						confirmacao.termoAceito(), codigoConfirmacao);

				DaoGenerico<Agendamento> agendamentoDAO = new DaoGenerico<>(manager, Agendamento.class);

				agendamentoDAO.adicionar(agendamento);

				for (DadosVisitante visitante : grupo) {
					Pessoa pessoa = buscarOuCadastrarPessoa(manager, visitante);

					PessoaAgendada participacao = new PessoaAgendada(agendamento, pessoa, visitante.tipoIngresso());

					pessoaDAO.adicionar(participacao);
				}

				transacao.commit();

				return agendamento.getCodigoConfirmacao();

			} catch (RuntimeException e) {

				if (transacao.isActive()) {

					try {
						transacao.rollback();

					} catch (RuntimeException erroRollback) {
						e.addSuppressed(erroRollback);
					}
				}

				throw e;
			}

		} finally {
			manager.close();
		}
	}

	private Pessoa buscarOuCadastrarPessoa(EntityManager manager, DadosVisitante visitante) {
		String cpf = PessoaAgendadaValidacao.normalizarCpf(visitante.cpf());
		String nome = visitante.nome().strip();

		manager.createNativeQuery("""
				INSERT INTO pessoa (cpf, nome)
				VALUES (?1, ?2)
				ON CONFLICT (cpf) DO NOTHING
				""").setParameter(1, cpf).setParameter(2, nome).executeUpdate();

		Pessoa pessoa = manager.find(Pessoa.class, cpf);

		if (!pessoa.getNome().equalsIgnoreCase(nome)) {
			throw new IllegalArgumentException("CPF_COM_OUTRO_NOME");
		}

		return pessoa;
	}

	public Optional<DadosComprovante> buscarComprovante(UUID codigo) {

		if (codigo == null) {
			return Optional.empty();
		}

		EntityManager manager = provider.getEntityManager();

		try {
			PessoaAgendadaDAO dao = new PessoaAgendadaDAO(manager);
			List<PessoaAgendada> participantes = dao.listarPorCodigoConfirmacao(codigo);

			if (participantes.isEmpty()) {
				return Optional.empty();
			}

			Agendamento agendamento = participantes.get(0).getAgendamento();
			HorarioMuseu horario = agendamento.getHorarioMuseu();

			List<DadosVisitante> visitantes = participantes.stream()
					.map(participante -> new DadosVisitante(participante.getNome(), participante.getCpf(),
							participante.getTipoIngresso()))
					.toList();

			DadosComprovante comprovante = new DadosComprovante(agendamento.getCodigoConfirmacao(),
					agendamento.getEmailResponsavel(), horario.getMuseu().getNome(), agendamento.getDataVisita(),
					horario.getHoraInicio(), visitantes);

			return Optional.of(comprovante);

		} finally {
			manager.close();
		}
	}

	public List<ParticipanteCancelamento> buscarParticipantesParaCancelamento(UUID codigo, String emailResponsavel) {

		if (codigo == null || emailResponsavel == null || emailResponsavel.isBlank()) {
			return List.of();
		}

		EntityManager manager = provider.getEntityManager();

		try {
			PessoaAgendadaDAO dao = new PessoaAgendadaDAO(manager);
			return dao.listarParaCancelamento(codigo, emailResponsavel.strip());
		} finally {
			manager.close();
		}
	}

	private Optional<Agendamento> buscarReservaParaCancelamento(EntityManager manager, UUID codigo,
			String emailResponsavel) {

		String jpql = """
				SELECT a
				FROM Agendamento a
				WHERE a.codigoConfirmacao = :codigo
				""";

		return manager.createQuery(jpql, Agendamento.class).setParameter("codigo", codigo)
				.setLockMode(LockModeType.PESSIMISTIC_WRITE).getResultList().stream().findFirst()
				.filter(reserva -> emailResponsavel == null || emailResponsavel.equals(reserva.getEmailResponsavel()));
	}

	public DadosComprovante cancelarParticipante(UUID codigo, String emailResponsavel, Long participacaoId) {

		if (participacaoId == null) {
			throw new IllegalArgumentException("PARTICIPANTE_NAO_ENCONTRADO");
		}

		return executarCancelamento(codigo, exigirEmailCancelamento(emailResponsavel), participacaoId);
	}

	public DadosComprovante cancelarGrupo(UUID codigo, String emailResponsavel) {
		return executarCancelamento(codigo, exigirEmailCancelamento(emailResponsavel), null);
	}

	public DadosComprovante cancelarGrupo(UUID codigo) {
		return executarCancelamento(codigo, null, null);
	}

	private String exigirEmailCancelamento(String emailResponsavel) {
		if (emailResponsavel == null || emailResponsavel.isBlank()) {
			throw new IllegalArgumentException("RESERVA_NAO_ENCONTRADA");
		}

		return emailResponsavel.strip();
	}

	private DadosComprovante executarCancelamento(UUID codigo, String emailResponsavel, Long participacaoId) {

		if (codigo == null) {
		    throw new IllegalArgumentException("RESERVA_NAO_ENCONTRADA");
		}

		EntityManager manager = provider.getEntityManager();

		try {
			EntityTransaction transacao = manager.getTransaction();

			try {
				transacao.begin();

				Agendamento reserva = buscarReservaParaCancelamento(manager, codigo, emailResponsavel)
						.orElseThrow(() -> new IllegalArgumentException("RESERVA_NAO_ENCONTRADA"));

				List<DadosVisitante> restantes = List.of();
				PessoaAgendada selecionado = null;

				if (participacaoId != null) {
					PessoaAgendadaDAO dao = new PessoaAgendadaDAO(manager);
					List<PessoaAgendada> participantes = dao.listarPorCodigoConfirmacao(codigo);

					selecionado = participantes.stream().filter(p -> participacaoId.equals(p.getId())).findFirst()
							.orElseThrow(() -> new IllegalArgumentException("PARTICIPANTE_NAO_ENCONTRADO"));

					restantes = participantes.stream().filter(p -> !participacaoId.equals(p.getId()))
							.map(p -> new DadosVisitante(p.getNome(), p.getCpf(), p.getTipoIngresso())).toList();
				}

				HorarioMuseu horario = reserva.getHorarioMuseu();

				DadosComprovante resultado = new DadosComprovante(reserva.getCodigoConfirmacao(),
						reserva.getEmailResponsavel(), horario.getMuseu().getNome(), reserva.getDataVisita(),
						horario.getHoraInicio(), restantes);

				if (restantes.isEmpty()) {
					manager.remove(reserva);
				} else {
					manager.remove(selecionado);
				}

				transacao.commit();
				return resultado;

			} catch (RuntimeException e) {
				if (transacao.isActive()) {
					try {
						transacao.rollback();
					} catch (RuntimeException erroRollback) {
						e.addSuppressed(erroRollback);
					}
				}
				throw e;
			}
		} finally {
			manager.close();
		}
	}

	private boolean mesmosDadosDaReserva(Agendamento existente, DadosVisita visita, DadosConfirmacao confirmacao) {

		HorarioMuseu horario = existente.getHorarioMuseu();

		DadosVisita visitaGravada = new DadosVisita(horario.getMuseu().getId(), horario.getId(),
				existente.getDataVisita(), horario.getHoraInicio());

		if (!visitaGravada.equals(visita)) {
			return false;
		}

		String email = confirmacao.email();

		if (email == null || !existente.getEmailResponsavel().equals(email.strip())) {
			return false;
		}

		return existente.isTermoAceito() == confirmacao.termoAceito();
	}

	private boolean mesmosVisitantes(EntityManager manager, Long agendamentoId, List<DadosVisitante> grupo) {

		List<PessoaAgendada> pessoasGravadas = manager.createQuery("""
				SELECT p
				FROM PessoaAgendada p
				WHERE p.agendamento.id = :id
				""", PessoaAgendada.class).setParameter("id", agendamentoId).getResultList();

		if (pessoasGravadas.size() != grupo.size()) {
			return false;
		}

		Set<DadosVisitante> gravados = new HashSet<>();

		for (PessoaAgendada pessoa : pessoasGravadas) {
			gravados.add(new DadosVisitante(pessoa.getNome().toUpperCase(), pessoa.getCpf(), pessoa.getTipoIngresso()));
		}

		for (DadosVisitante visitante : grupo) {

			DadosVisitante normalizado = new DadosVisitante(visitante.nome().strip().toUpperCase(),
					PessoaAgendadaValidacao.normalizarCpf(visitante.cpf()), visitante.tipoIngresso());

			if (!gravados.contains(normalizado)) {
				return false;
			}
		}

		return true;
	}

	public List<ResumoAgendamento> listarPorMuseuEData(Long museuId, LocalDate dataVisita) {

		EntityManager manager = provider.getEntityManager();

		try {
			PessoaAgendadaDAO dao = new PessoaAgendadaDAO(manager);
			return dao.listarAgendamentosPorMuseuEData(museuId, dataVisita);
		} finally {
			manager.close();
		}
	}

}// class AgendamentoServico.