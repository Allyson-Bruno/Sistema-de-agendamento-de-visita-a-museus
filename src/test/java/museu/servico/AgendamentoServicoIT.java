package museu.servico;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import javax.persistence.EntityManager;
import javax.persistence.EntityTransaction;
import javax.persistence.PersistenceException;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import museu.dao.PessoaAgendadaDAO;
import museu.dto.DadosComprovante;
import museu.dto.DadosConfirmacao;
import museu.dto.DadosVisita;
import museu.dto.DadosVisitante;
import museu.dto.ParticipanteCancelamento;
import museu.dto.ResumoDiario;
import museu.dto.UsuarioAutenticado;
import museu.dto.VisitanteSessao;
import museu.modelo.Agendamento;
import museu.modelo.PerfilUsuario;
import museu.modelo.Pessoa;
import museu.modelo.PessoaAgendada;
import museu.modelo.RegistroComparecimento;
import museu.modelo.TipoIngresso;
import museu.util.JPAProvider;

public class AgendamentoServicoIT {

	private JPAProvider provider;
	private AgendamentoServico servico;

	private Long museuId;
	private String nomeMuseu;
	private Long horarioId;

	private LocalDate dataVisita;

	private static final LocalTime HORARIO = LocalTime.of(10, 0);

	private static final String EMAIL = "teste@example.com";

	private static final DadosVisitante ANA = new DadosVisitante("Ana", "52998224725", TipoIngresso.INTEIRO);

	private static final DadosVisitante BRUNO = new DadosVisitante("Bruno", "11144477735", TipoIngresso.MEIA_ENTRADA);

	@BeforeEach
	public void prepararTeste() {

		provider = new JPAProvider();
		provider.inicializar();

		servico = new AgendamentoServico(provider);

		dataVisita = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.SATURDAY));

		criarMuseuDeTeste();
	}

	private void criarMuseuDeTeste() {

		EntityManager manager = provider.getEntityManager();
		EntityTransaction transacao = manager.getTransaction();

		try {

			transacao.begin();

			String sql = """
					WITH novo_museu AS (
					    INSERT INTO museu
					        (nome, capacidade_por_horario)
					    VALUES (?1, 2)
					    RETURNING id
					),
					novo_horario AS (
					    INSERT INTO horario_museu
					        (museu_id, hora_inicio)
					    SELECT id, TIME '10:00:00'
					    FROM novo_museu
					    RETURNING id, museu_id
					)
					SELECT museu_id, id
					FROM novo_horario
					""";

			nomeMuseu = "Museu Teste " + UUID.randomUUID();

			Object[] resultado = (Object[]) manager.createNativeQuery(sql).setParameter(1, nomeMuseu).getSingleResult();

			museuId = ((Number) resultado[0]).longValue();
			horarioId = ((Number) resultado[1]).longValue();

			transacao.commit();

		} catch (RuntimeException e) {

			if (transacao.isActive()) {
				transacao.rollback();
			}

			throw e;

		} finally {
			manager.close();
		}
	}

	private boolean tentarConfirmarReserva(DadosVisita visita, DadosVisitante visitante, CyclicBarrier barreira)
			throws Exception {

		DadosConfirmacao confirmacao = new DadosConfirmacao(EMAIL, true, 1, 1L);

		// Aguarda os dois usuários estarem preparados.
		barreira.await(10, TimeUnit.SECONDS);

		try {

			servico.confirmarAgendamento(visita, confirmacao, List.of(visitante), UUID.randomUUID());

			return true;

		} catch (IllegalArgumentException e) {

			if ("VAGAS_INSUFICIENTES".equals(e.getMessage())) {
				return false;
			}

			throw e;
		}
	}

	@Test
	public void deveGravarAgendamentoComDoisVisitantes() {

		DadosVisita visita = new DadosVisita(museuId, horarioId, dataVisita, HORARIO);

		DadosConfirmacao confirmacao = new DadosConfirmacao(EMAIL, true, 2, 2L);

		List<DadosVisitante> visitantes = List.of(ANA, BRUNO);

		UUID codigo = UUID.randomUUID();

		UUID codigoRetornado = servico.confirmarAgendamento(visita, confirmacao, visitantes, codigo);

		assertEquals(codigo, codigoRetornado);

		EntityManager manager = provider.getEntityManager();

		try {

			Agendamento agendamento = manager.createQuery("""
					SELECT a
					FROM Agendamento a
					WHERE a.codigoConfirmacao = :codigo
					""", Agendamento.class).setParameter("codigo", codigo).getSingleResult();

			assertNotNull(agendamento.getId());

			assertEquals(EMAIL, agendamento.getEmailResponsavel());

			assertEquals(dataVisita, agendamento.getDataVisita());

			assertEquals(horarioId, agendamento.getHorarioMuseu().getId());

			assertTrue(agendamento.isTermoAceito());

			List<PessoaAgendada> pessoas = manager.createQuery("""
					SELECT p
					FROM PessoaAgendada p
					WHERE p.agendamento.id = :agendamentoId
					ORDER BY p.pessoa.nome
					""", PessoaAgendada.class).setParameter("agendamentoId", agendamento.getId()).getResultList();

			assertEquals(2, pessoas.size());

			assertEquals("Ana", pessoas.get(0).getNome());

			assertEquals("52998224725", pessoas.get(0).getCpf());

			assertEquals(TipoIngresso.INTEIRO, pessoas.get(0).getTipoIngresso());

			assertEquals("Bruno", pessoas.get(1).getNome());

			assertEquals("11144477735", pessoas.get(1).getCpf());

			assertEquals(TipoIngresso.MEIA_ENTRADA, pessoas.get(1).getTipoIngresso());

		} finally {
			manager.close();
		}
	}

	@Test
	public void deveRejeitarReservaAcimaDaCapacidade() {

		DadosVisita visita = new DadosVisita(museuId, horarioId, dataVisita, HORARIO);

		DadosConfirmacao confirmacao = new DadosConfirmacao(EMAIL, true, 3, 3L);

		DadosVisitante carlos = new DadosVisitante("Carlos", "12345678909", TipoIngresso.INTEIRO);

		IllegalArgumentException erro = assertThrows(IllegalArgumentException.class, () -> servico
				.confirmarAgendamento(visita, confirmacao, List.of(ANA, BRUNO, carlos), UUID.randomUUID()));

		assertEquals("VAGAS_INSUFICIENTES", erro.getMessage());

		assertEquals(0L, contarAgendamentos());
		assertEquals(0L, contarVisitantes());
	}

	@Test
	public void deveReconhecerMesmaReservaMesmoComHorarioLotado() {
		DadosVisita visita = new DadosVisita(museuId, horarioId, dataVisita, HORARIO);

		DadosConfirmacao confirmacao = new DadosConfirmacao(EMAIL, true, 2, 2L);

		UUID codigo = UUID.randomUUID();

		UUID primeiraResposta = servico.confirmarAgendamento(visita, confirmacao, List.of(ANA, BRUNO), codigo);

		UUID segundaResposta = servico.confirmarAgendamento(visita, confirmacao, List.of(BRUNO, ANA), codigo);

		assertEquals(codigo, primeiraResposta);
		assertEquals(codigo, segundaResposta);
		assertEquals(1L, contarAgendamentos());
		assertEquals(2L, contarVisitantes());
	}

	@Test
	public void deveRealizarRollbackAoFalharSegundoVisitante() {

		DadosVisita visita = new DadosVisita(museuId, horarioId, dataVisita, HORARIO);

		DadosConfirmacao confirmacao = new DadosConfirmacao(EMAIL, true, 2, 2L);

		DadosVisitante visitanteInvalido = new DadosVisitante("Bruno\0Teste", "11144477735", TipoIngresso.MEIA_ENTRADA);

		PersistenceException erro = assertThrows(PersistenceException.class, () -> servico.confirmarAgendamento(visita,
				confirmacao, List.of(ANA, visitanteInvalido), UUID.randomUUID()));

		assertEquals("22021", obterEstadoSql(erro));

		assertEquals(0L, contarAgendamentos());
		assertEquals(0L, contarVisitantes());
	}

	@Test
	public void devePermitirApenasUmaReservaParaUltimaVaga() throws Exception {

		DadosVisita visita = new DadosVisita(museuId, horarioId, dataVisita, HORARIO);

		DadosConfirmacao confirmacao = new DadosConfirmacao(EMAIL, true, 1, 2L);

		DadosVisitante carlos = new DadosVisitante("Carlos", "12345678909", TipoIngresso.INTEIRO);

		// Ocupa a primeira vaga.
		servico.confirmarAgendamento(visita, confirmacao, List.of(ANA), UUID.randomUUID());

		assertEquals(1L, contarAgendamentos());
		assertEquals(1L, contarVisitantes());

		// Cria duas threads para simular dois usuários.
		ExecutorService executor = Executors.newFixedThreadPool(2);

		CyclicBarrier barreira = new CyclicBarrier(2);

		try {

			Future<Boolean> reservaBruno = executor.submit(() -> tentarConfirmarReserva(visita, BRUNO, barreira));

			Future<Boolean> reservaCarlos = executor.submit(() -> tentarConfirmarReserva(visita, carlos, barreira));

			boolean resultadoBruno = reservaBruno.get(20, TimeUnit.SECONDS);

			boolean resultadoCarlos = reservaCarlos.get(20, TimeUnit.SECONDS);

			// Apenas um dos dois deve conseguir reservar.
			assertNotEquals(resultadoBruno, resultadoCarlos);

			// Verifica a quantidade efetivamente gravada no banco.
			assertEquals(2L, contarAgendamentos());
			assertEquals(2L, contarVisitantes());

		} finally {

			executor.shutdownNow();

			assertTrue(executor.awaitTermination(10, TimeUnit.SECONDS));
		}
	}

	@Test
	public void deveRejeitarMesmoCodigoParaOutroVisitante() {
		DadosVisita visita = new DadosVisita(museuId, horarioId, dataVisita, HORARIO);

		DadosConfirmacao confirmacao = new DadosConfirmacao(EMAIL, true, 1, 2L);

		UUID codigo = UUID.randomUUID();

		servico.confirmarAgendamento(visita, confirmacao, List.of(ANA), codigo);

		IllegalArgumentException erro = assertThrows(IllegalArgumentException.class,
				() -> servico.confirmarAgendamento(visita, confirmacao, List.of(BRUNO), codigo));

		assertEquals("Este código já pertence a outra solicitação de reserva.", erro.getMessage());
		assertEquals(1L, contarAgendamentos());
		assertEquals(1L, contarVisitantes());
	}

	@Test
	public void devePermitirMesmaPessoaEmAgendamentosDiferentes() {

		DadosVisita visita = new DadosVisita(museuId, horarioId, dataVisita, HORARIO);

		DadosConfirmacao confirmacao = new DadosConfirmacao(EMAIL, true, 1, 2L);

		DadosVisitante anaEmMaiusculas = new DadosVisitante("ANA", ANA.cpf(), ANA.tipoIngresso());

		UUID primeiraReserva = servico.confirmarAgendamento(visita, confirmacao, List.of(ANA), UUID.randomUUID());

		UUID segundaReserva = servico.confirmarAgendamento(visita, confirmacao, List.of(anaEmMaiusculas),
				UUID.randomUUID());

		assertNotEquals(primeiraReserva, segundaReserva);
		assertEquals(2L, contarAgendamentos());
		assertEquals(2L, contarVisitantes());
	}

	@Test
	public void deveRejeitarCpfCadastradoComOutroNome() {

		DadosVisita visita = new DadosVisita(museuId, horarioId, dataVisita, HORARIO);

		DadosConfirmacao confirmacao = new DadosConfirmacao(EMAIL, true, 1, 2L);

		servico.confirmarAgendamento(visita, confirmacao, List.of(ANA), UUID.randomUUID());

		DadosVisitante outroVisitante = new DadosVisitante("Andre", ANA.cpf(), ANA.tipoIngresso());

		IllegalArgumentException erro = assertThrows(IllegalArgumentException.class,
				() -> servico.confirmarAgendamento(visita, confirmacao, List.of(outroVisitante), UUID.randomUUID()));

		assertEquals("CPF_COM_OUTRO_NOME", erro.getMessage());
		assertEquals(1L, contarAgendamentos());
		assertEquals(1L, contarVisitantes());
	}

	@Test
	public void deveBuscarComprovanteComDoisVisitantes() {
		DadosVisita visita = new DadosVisita(museuId, horarioId, dataVisita, HORARIO);

		DadosConfirmacao confirmacao = new DadosConfirmacao(EMAIL, true, 2, 2L);

		List<DadosVisitante> grupo = List.of(ANA, BRUNO);

		UUID codigo = servico.confirmarAgendamento(visita, confirmacao, grupo, UUID.randomUUID());

		DadosComprovante comprovante = servico.buscarComprovante(codigo)
				.orElseThrow(() -> new AssertionError("O comprovante da reserva confirmada deveria existir."));

		assertEquals(codigo, comprovante.codigoConfirmacao());
		assertEquals(EMAIL, comprovante.emailResponsavel());
		assertEquals(nomeMuseu, comprovante.nomeMuseu());
		assertEquals(dataVisita, comprovante.dataVisita());
		assertEquals(HORARIO, comprovante.horaInicio());
		assertEquals(2, comprovante.totalVisitantes());
		assertEquals(grupo, comprovante.visitantes());
	}

	@Test
	public void deveRetornarVazioParaCodigoDeComprovanteInexistente() {
		UUID codigoSemReserva = UUID.randomUUID();

		assertTrue(servico.buscarComprovante(codigoSemReserva).isEmpty());
	}

	private UUID confirmarReservaParaConsulta() {
		DadosVisita visita = new DadosVisita(museuId, horarioId, dataVisita, HORARIO);

		DadosConfirmacao confirmacao = new DadosConfirmacao(EMAIL, true, 2, 2L);

		return servico.confirmarAgendamento(visita, confirmacao, List.of(ANA, BRUNO), UUID.randomUUID());
	}

	@Test
	public void deveListarParticipantesQuandoCodigoEEmailCorrespondem() {
		UUID codigo = confirmarReservaParaConsulta();

		List<ParticipanteCancelamento> participantes = servico.buscarParticipantesParaCancelamento(codigo, EMAIL);

		assertEquals(2, participantes.size());

		ParticipanteCancelamento ana = participantes.get(0);
		ParticipanteCancelamento bruno = participantes.get(1);

		assertEquals(ANA.nome(), ana.nome());
		assertEquals(ANA.cpf(), ana.cpf());
		assertEquals(BRUNO.nome(), bruno.nome());
		assertEquals(BRUNO.cpf(), bruno.cpf());

		assertNotNull(ana.participacaoId());
		assertNotNull(bruno.participacaoId());
		assertNotEquals(ana.participacaoId(), bruno.participacaoId());
	}

	@Test
	public void deveRetornarListaVaziaQuandoEmailNaoCorresponde() {
		UUID codigo = confirmarReservaParaConsulta();

		List<ParticipanteCancelamento> participantes = servico.buscarParticipantesParaCancelamento(codigo,
				"outro@example.com");

		assertTrue(participantes.isEmpty());
	}

	@Test
	public void deveRetornarListaVaziaQuandoCodigoNaoCorresponde() {
		confirmarReservaParaConsulta();

		List<ParticipanteCancelamento> participantes = servico.buscarParticipantesParaCancelamento(UUID.randomUUID(),
				EMAIL);

		assertTrue(participantes.isEmpty());
	}

	@Test
	public void deveCancelarUmaParticipacaoEManterAReserva() {
		UUID codigo = confirmarReservaParaConsulta();

		List<ParticipanteCancelamento> antes = servico.buscarParticipantesParaCancelamento(codigo, EMAIL);

		ParticipanteCancelamento ana = antes.get(0);
		ParticipanteCancelamento bruno = antes.get(1);

		assertEquals(ANA.cpf(), ana.cpf());
		assertEquals(BRUNO.cpf(), bruno.cpf());

		DadosComprovante resultado = servico.cancelarParticipante(codigo, EMAIL, ana.participacaoId());

		assertEquals(codigo, resultado.codigoConfirmacao());
		assertEquals(List.of(BRUNO), resultado.visitantes());

		List<ParticipanteCancelamento> depois = servico.buscarParticipantesParaCancelamento(codigo, EMAIL);

		assertEquals(List.of(bruno), depois);
		assertEquals(1L, contarAgendamentos());
		assertEquals(1L, contarVisitantes());
	}

	@Test
	public void deveEncerrarReservaAoCancelarUltimoVisitante() {
		DadosVisita visita = new DadosVisita(museuId, horarioId, dataVisita, HORARIO);

		DadosConfirmacao confirmacao = new DadosConfirmacao(EMAIL, true, 1, 2L);

		UUID codigo = servico.confirmarAgendamento(visita, confirmacao, List.of(ANA), UUID.randomUUID());

		Long participacaoId = servico.buscarParticipantesParaCancelamento(codigo, EMAIL).get(0).participacaoId();

		DadosComprovante resultado = servico.cancelarParticipante(codigo, EMAIL, participacaoId);

		assertEquals(codigo, resultado.codigoConfirmacao());
		assertEquals(EMAIL, resultado.emailResponsavel());
		assertEquals(0, resultado.totalVisitantes());

		assertEquals(0L, contarAgendamentos());
		assertEquals(0L, contarVisitantes());
		assertTrue(servico.buscarComprovante(codigo).isEmpty());

		EntityManager manager = provider.getEntityManager();
		try {
			Pessoa pessoa = manager.find(Pessoa.class, ANA.cpf());
			assertNotNull(pessoa);
			assertEquals(ANA.nome(), pessoa.getNome());
		} finally {
			manager.close();
		}
	}

	@Test
	public void deveRejeitarParticipacaoDeOutraReserva() {
		DadosVisita visita = new DadosVisita(museuId, horarioId, dataVisita, HORARIO);

		DadosConfirmacao confirmacao = new DadosConfirmacao(EMAIL, true, 1, 2L);

		UUID codigoA = servico.confirmarAgendamento(visita, confirmacao, List.of(ANA), UUID.randomUUID());

		UUID codigoB = servico.confirmarAgendamento(visita, confirmacao, List.of(ANA), UUID.randomUUID());

		List<ParticipanteCancelamento> participantesA = servico.buscarParticipantesParaCancelamento(codigoA, EMAIL);

		List<ParticipanteCancelamento> participantesB = servico.buscarParticipantesParaCancelamento(codigoB, EMAIL);

		Long idDaReservaB = participantesB.get(0).participacaoId();

		IllegalArgumentException erro = assertThrows(IllegalArgumentException.class,
				() -> servico.cancelarParticipante(codigoA, EMAIL, idDaReservaB));

		assertEquals("PARTICIPANTE_NAO_ENCONTRADO", erro.getMessage());

		assertEquals(participantesA, servico.buscarParticipantesParaCancelamento(codigoA, EMAIL));
		assertEquals(participantesB, servico.buscarParticipantesParaCancelamento(codigoB, EMAIL));
		assertEquals(2L, contarVisitantes());
	}

	@Test
	public void deveCancelarGrupoInteiroELiberarTodasAsVagas() {
		UUID codigo = confirmarReservaParaConsulta();

		assertEquals(2L, contarVisitantes());

		DadosComprovante resultado = servico.cancelarGrupo(codigo, EMAIL);

		assertEquals(codigo, resultado.codigoConfirmacao());
		assertEquals(EMAIL, resultado.emailResponsavel());
		assertEquals(nomeMuseu, resultado.nomeMuseu());
		assertEquals(dataVisita, resultado.dataVisita());
		assertEquals(HORARIO, resultado.horaInicio());
		assertEquals(0, resultado.totalVisitantes());

		assertEquals(0L, contarAgendamentos());
		assertEquals(0L, contarVisitantes());
		assertTrue(servico.buscarComprovante(codigo).isEmpty());
	}

	@Test
	public void deveCancelarGrupoSomentePeloCodigo() {
		UUID codigo = confirmarReservaParaConsulta();
		assertEquals(2L, contarVisitantes());

		servico.cancelarGrupo(codigo);

		assertEquals(0L, contarAgendamentos());
		assertEquals(0L, contarVisitantes());
		assertTrue(servico.buscarComprovante(codigo).isEmpty());

		IllegalArgumentException erro = assertThrows(IllegalArgumentException.class,
				() -> servico.cancelarGrupo(codigo));

		assertEquals("RESERVA_NAO_ENCONTRADA", erro.getMessage());
	}

	@Test
	public void devePreservarGrupoQuandoEmailObrigatorioNaoForInformado() {
		UUID codigo = confirmarReservaParaConsulta();

		for (String email : new String[] { null, "   " }) {
			IllegalArgumentException erro = assertThrows(IllegalArgumentException.class,
					() -> servico.cancelarGrupo(codigo, email));

			assertEquals("RESERVA_NAO_ENCONTRADA", erro.getMessage());
		}

		assertEquals(1L, contarAgendamentos());
		assertEquals(2L, contarVisitantes());
	}

	@Test
	public void devePreservarGrupoQuandoEmailDoCancelamentoNaoCorresponde() {
		UUID codigo = confirmarReservaParaConsulta();

		IllegalArgumentException erro = assertThrows(IllegalArgumentException.class,
				() -> servico.cancelarGrupo(codigo, "outro@example.com"));

		assertEquals("RESERVA_NAO_ENCONTRADA", erro.getMessage());
		assertEquals(1L, contarAgendamentos());
		assertEquals(2L, contarVisitantes());
	}

	@Test
	public void deveListarVisitantesSomenteDaSessaoConsultada() {
		confirmarReservaParaConsulta();

		ComparecimentoServico comparecimento = new ComparecimentoServico(provider);
		UsuarioAutenticado funcionario = new UsuarioAutenticado(7L, PerfilUsuario.FUNCIONARIO, museuId);

		List<VisitanteSessao> visitantes = comparecimento.listarVisitantes(funcionario, museuId, dataVisita, horarioId);

		assertEquals(List.of("Ana", "Bruno"), visitantes.stream().map(VisitanteSessao::nome).toList());

		// Mesmo museu e horário, mas em outra data.
		assertTrue(comparecimento.listarVisitantes(funcionario, museuId, dataVisita.plusWeeks(1), horarioId).isEmpty());

		// Mesmo museu e data, mas com um ID de horário sem reservas.
		Long horarioInexistenteId = Long.MAX_VALUE;
		assertTrue(comparecimento.listarVisitantes(funcionario, museuId, dataVisita, horarioInexistenteId).isEmpty());

		// O administrador pode consultar ambos os museus. Ainda assim, o horário
		// do museu de teste não pode trazer visitantes para o Museu da Loucura.
		UsuarioAutenticado admin = new UsuarioAutenticado(8L, PerfilUsuario.ADMIN, null);
		Long outroMuseuId = buscarIdMuseuDaLoucura();

		assertTrue(comparecimento.listarVisitantes(admin, outroMuseuId, dataVisita, horarioId).isEmpty());
	}

	@Test
	public void deveCorrigirPresencaParaAusenciaMantendoOMesmoRegistro() {
		confirmarReservaParaConsulta();

		ComparecimentoServico comparecimento = new ComparecimentoServico(provider);
		RelatorioDiarioServico relatorio = new RelatorioDiarioServico(provider);

		UsuarioAutenticado funcionario = new UsuarioAutenticado(7L, PerfilUsuario.FUNCIONARIO, museuId);

		VisitanteSessao ana = comparecimento.listarVisitantes(funcionario, museuId, dataVisita, horarioId).stream()
				.filter(visitante -> ANA.cpf().equals(visitante.cpf())).findFirst()
				.orElseThrow(() -> new AssertionError("Ana deveria aparecer na sessão."));

		// Ana e Bruno estão pendentes.
		assertNull(ana.compareceu());
		assertEquals(new ResumoDiario(1L, 2L, 0L), relatorio.consultar(funcionario, museuId, dataVisita));

		// Ana recebe a marcação de presença.
		comparecimento.registrarComparecimento(funcionario, ana.participacaoId(), true);

		RegistroComparecimento primeiraMarcacao = buscarRegistroDaParticipacao(ana.participacaoId());

		assertTrue(primeiraMarcacao.isCompareceu());
		assertEquals(new ResumoDiario(1L, 2L, 1L), relatorio.consultar(funcionario, museuId, dataVisita));

		// O funcionário corrige a marcação de Ana para ausência.
		comparecimento.registrarComparecimento(funcionario, ana.participacaoId(), false);

		RegistroComparecimento marcacaoCorrigida = buscarRegistroDaParticipacao(ana.participacaoId());

		assertFalse(marcacaoCorrigida.isCompareceu());
		assertEquals(primeiraMarcacao.getId(), marcacaoCorrigida.getId());
		assertEquals(new ResumoDiario(1L, 2L, 0L), relatorio.consultar(funcionario, museuId, dataVisita));
	}

	@Test
	public void deveImpedirQueFuncionarioDeOutroMuseuAlterePresenca() {
		confirmarReservaParaConsulta();

		ComparecimentoServico comparecimento = new ComparecimentoServico(provider);
		UsuarioAutenticado funcionarioDoMuseu = new UsuarioAutenticado(7L, PerfilUsuario.FUNCIONARIO, museuId);

		VisitanteSessao ana = comparecimento.listarVisitantes(funcionarioDoMuseu, museuId, dataVisita, horarioId)
				.stream().filter(visitante -> ANA.cpf().equals(visitante.cpf())).findFirst()
				.orElseThrow(() -> new AssertionError("Ana deveria aparecer na sessão."));

		Long participacaoId = ana.participacaoId();
		comparecimento.registrarComparecimento(funcionarioDoMuseu, participacaoId, true);

		Long outroMuseuId = buscarIdMuseuDaLoucura();
		UsuarioAutenticado funcionarioDeOutroMuseu = new UsuarioAutenticado(8L, PerfilUsuario.FUNCIONARIO,
				outroMuseuId);

		assertThrows(SecurityException.class,
				() -> comparecimento.registrarComparecimento(funcionarioDeOutroMuseu, participacaoId, false));

		RegistroComparecimento registro = buscarRegistroDaParticipacao(participacaoId);
		assertTrue(registro.isCompareceu(), "A presença deveria continuar confirmada após a tentativa recusada.");
	}

	@Test
	public void deveContarUmaReservaComDoisVisitantesEUmaPresenca() {
		confirmarReservaParaConsulta();

		ComparecimentoServico comparecimento = new ComparecimentoServico(provider);
		UsuarioAutenticado funcionario = new UsuarioAutenticado(7L, PerfilUsuario.FUNCIONARIO, museuId);

		VisitanteSessao ana = comparecimento.listarVisitantes(funcionario, museuId, dataVisita, horarioId).stream()
				.filter(visitante -> ANA.cpf().equals(visitante.cpf())).findFirst()
				.orElseThrow(() -> new AssertionError("Ana deveria aparecer na sessão."));

		comparecimento.registrarComparecimento(funcionario, ana.participacaoId(), true);

		EntityManager manager = provider.getEntityManager();

		try {
			PessoaAgendadaDAO dao = new PessoaAgendadaDAO(manager);

			ResumoDiario diaComReserva = dao.consultarResumoDiario(museuId, dataVisita);
			assertEquals(new ResumoDiario(1L, 2L, 1L), diaComReserva);

			ResumoDiario diaSemReserva = dao.consultarResumoDiario(museuId, dataVisita.plusDays(1));
			assertEquals(new ResumoDiario(0L, 0L, 0L), diaSemReserva);
		} finally {
			manager.close();
		}
	}

	@Test
	public void deveRestringirRelatorioDiarioConformePerfilEMuseu() {
		confirmarReservaParaConsulta();

		RelatorioDiarioServico relatorio = new RelatorioDiarioServico(provider);

		UsuarioAutenticado funcionarioDoMuseu = new UsuarioAutenticado(7L, PerfilUsuario.FUNCIONARIO, museuId);

		UsuarioAutenticado admin = new UsuarioAutenticado(8L, PerfilUsuario.ADMIN, null);

		UsuarioAutenticado funcionarioDeOutroMuseu = new UsuarioAutenticado(9L, PerfilUsuario.FUNCIONARIO,
				buscarIdMuseuDaLoucura());

		ResumoDiario esperado = new ResumoDiario(1L, 2L, 0L);

		assertEquals(esperado, relatorio.consultar(funcionarioDoMuseu, museuId, dataVisita));

		assertEquals(esperado, relatorio.consultar(admin, museuId, dataVisita));

		assertThrows(SecurityException.class, () -> relatorio.consultar(funcionarioDeOutroMuseu, museuId, dataVisita));
	}

	@Test
	public void deveAtualizarRelatorioAposCancelamentoIndividualETotal() {
		UUID codigo = confirmarReservaParaConsulta();

		RelatorioDiarioServico relatorio = new RelatorioDiarioServico(provider);
		UsuarioAutenticado funcionario = new UsuarioAutenticado(7L, PerfilUsuario.FUNCIONARIO, museuId);

		assertEquals(new ResumoDiario(1L, 2L, 0L), relatorio.consultar(funcionario, museuId, dataVisita));

		ParticipanteCancelamento bruno = servico.buscarParticipantesParaCancelamento(codigo, EMAIL).stream()
				.filter(participante -> BRUNO.cpf().equals(participante.cpf())).findFirst()
				.orElseThrow(() -> new AssertionError("Bruno deveria estar na reserva."));

		servico.cancelarParticipante(codigo, EMAIL, bruno.participacaoId());

		assertEquals(new ResumoDiario(1L, 1L, 0L), relatorio.consultar(funcionario, museuId, dataVisita),
				"A reserva de Ana deve continuar no relatório após o cancelamento de Bruno.");

		servico.cancelarGrupo(codigo, EMAIL);

		assertEquals(new ResumoDiario(0L, 0L, 0L), relatorio.consultar(funcionario, museuId, dataVisita),
				"Após o cancelamento total, o dia deve ficar sem reservas no museu de teste.");
	}

	@Test
	public void deveSomarParticipacoesDeDoisHorariosNoRelatorioDiario() {
		// Primeira reserva, às 10h, com Ana e Bruno.
		confirmarReservaParaConsulta();

		// Segunda reserva, às 14h, apenas com Ana.
		LocalTime horaTarde = LocalTime.of(14, 0);
		Long horarioTardeId = criarHorarioDeTeste(horaTarde);

		DadosVisita visitaTarde = new DadosVisita(museuId, horarioTardeId, dataVisita, horaTarde);

		DadosConfirmacao confirmacao = new DadosConfirmacao(EMAIL, true, 1, 2L);

		servico.confirmarAgendamento(visitaTarde, confirmacao, List.of(ANA), UUID.randomUUID());

		UsuarioAutenticado funcionario = new UsuarioAutenticado(7L, PerfilUsuario.FUNCIONARIO, museuId);

		RelatorioDiarioServico relatorio = new RelatorioDiarioServico(provider);
		ComparecimentoServico comparecimento = new ComparecimentoServico(provider);

		// As três participações ainda estão pendentes.
		assertEquals(new ResumoDiario(2L, 3L, 0L), relatorio.consultar(funcionario, museuId, dataVisita));

		List<VisitanteSessao> visitantesTarde = comparecimento.listarVisitantes(funcionario, museuId, dataVisita,
				horarioTardeId);

		assertEquals(1, visitantesTarde.size());

		VisitanteSessao anaTarde = visitantesTarde.get(0);
		assertEquals(ANA.cpf(), anaTarde.cpf());

		comparecimento.registrarComparecimento(funcionario, anaTarde.participacaoId(), true);

		assertEquals(new ResumoDiario(2L, 3L, 1L), relatorio.consultar(funcionario, museuId, dataVisita));
	}

	@AfterEach
	public void finalizarTeste() {

		if (provider == null) {
			return;
		}

		try {

			if (museuId != null && horarioId != null) {
				removerDadosDeTeste();
			}

		} finally {
			provider.encerrar();
		}
	}

	private void removerDadosDeTeste() {

		EntityManager manager = provider.getEntityManager();
		EntityTransaction transacao = manager.getTransaction();

		try {

			transacao.begin();

			manager.createNativeQuery("""
					DELETE FROM agendamento
					WHERE horario_museu_id IN (
					    SELECT id
					    FROM horario_museu
					    WHERE museu_id = ?1
					)
					""").setParameter(1, museuId).executeUpdate();

			manager.createNativeQuery("""
					DELETE FROM horario_museu
					WHERE museu_id = ?1
					""").setParameter(1, museuId).executeUpdate();

			manager.createNativeQuery("""
					DELETE FROM museu
					WHERE id = ?1
					""").setParameter(1, museuId).executeUpdate();

			transacao.commit();

		} catch (RuntimeException e) {

			if (transacao.isActive()) {
				transacao.rollback();
			}

			throw e;

		} finally {
			manager.close();
		}
	}

	@Test
	public void deveAtualizarOcupacaoAposConfirmacao() {

		DadosVisita visita = new DadosVisita(museuId, horarioId, dataVisita, HORARIO);

		DadosConfirmacao confirmacao = new DadosConfirmacao(EMAIL, true, 2, 2L);

		EntityManager manager = provider.getEntityManager();

		try {

			PessoaAgendadaDAO dao = new PessoaAgendadaDAO(manager);

			long ocupacaoInicial = dao.contarPorHorarioEData(horarioId, dataVisita);

			assertEquals(0L, ocupacaoInicial);

			servico.confirmarAgendamento(visita, confirmacao, List.of(ANA, BRUNO), UUID.randomUUID());

			long ocupacaoFinal = dao.contarPorHorarioEData(horarioId, dataVisita);

			assertEquals(2L, ocupacaoFinal);

		} finally {
			manager.close();
		}
	}

	private long contarAgendamentos() {

		EntityManager manager = provider.getEntityManager();

		try {

			return manager.createQuery("""
					SELECT COUNT(a)
					FROM Agendamento a
					WHERE a.horarioMuseu.id = :horarioId
					  AND a.dataVisita = :dataVisita
					""", Long.class).setParameter("horarioId", horarioId).setParameter("dataVisita", dataVisita)
					.getSingleResult();

		} finally {
			manager.close();
		}
	}

	private long contarVisitantes() {

		EntityManager manager = provider.getEntityManager();

		try {

			PessoaAgendadaDAO dao = new PessoaAgendadaDAO(manager);

			return dao.contarPorHorarioEData(horarioId, dataVisita);

		} finally {
			manager.close();
		}
	}

	private String obterEstadoSql(Throwable erro) {

		while (erro != null) {

			if (erro instanceof SQLException sqlException) {
				return sqlException.getSQLState();
			}

			erro = erro.getCause();
		}

		return null;
	}

	private Long buscarIdMuseuDaLoucura() {
		EntityManager manager = provider.getEntityManager();

		try {
			return manager.createQuery("""
					SELECT m.id
					FROM Museu m
					WHERE m.nome = :nome
					""", Long.class).setParameter("nome", "Museu da Loucura").getSingleResult();
		} finally {
			manager.close();
		}
	}

	private RegistroComparecimento buscarRegistroDaParticipacao(Long participacaoId) {
		EntityManager manager = provider.getEntityManager();

		try {
			return manager.createQuery("""
					SELECT r
					FROM RegistroComparecimento r
					WHERE r.pessoaAgendada.id = :participacaoId
					""", RegistroComparecimento.class).setParameter("participacaoId", participacaoId).getSingleResult();
		} finally {
			manager.close();
		}
	}

	private Long criarHorarioDeTeste(LocalTime hora) {
		EntityManager manager = provider.getEntityManager();

		try {
			EntityTransaction transacao = manager.getTransaction();

			try {
				transacao.begin();

				Number id = (Number) manager.createNativeQuery("""
						INSERT INTO horario_museu (museu_id, hora_inicio)
						VALUES (?1, ?2)
						RETURNING id
						""").setParameter(1, museuId).setParameter(2, hora).getSingleResult();

				transacao.commit();
				return id.longValue();
			} finally {
				if (transacao.isActive()) {
					transacao.rollback();
				}
			}
		} finally {
			manager.close();
		}
	}

}// class AgendamentoServicoIT.