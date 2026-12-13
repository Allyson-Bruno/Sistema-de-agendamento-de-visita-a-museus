package museu.testes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import javax.persistence.EntityManager;
import javax.persistence.EntityTransaction;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import museu.dao.UsuarioDAO;
import museu.dto.DadosCadastroFuncionario;
import museu.dto.UsuarioAutenticado;
import museu.modelo.Funcionario;
import museu.modelo.PerfilUsuario;
import museu.modelo.Usuario;
import museu.servico.AutenticacaoServico;
import museu.servico.CadastroFuncionarioServico;
import museu.util.JPAProvider;

public class CadastroFuncionarioServicoIT {

	private static final String NOME_ANA = "Ana Silva";
	private static final String CPF_ANA = "684.731.902-03";
	private static final String CPF_ANA_SEM_PONTUACAO = "68473190203";
	private static final String SENHA_ANA = "senha-de-teste";

	private static final String NOME_BRUNO = "Bruno Santos";
	private static final String CPF_BRUNO = "111.444.777-35";
	private static final String SENHA_BRUNO = "senha-do-bruno";

	private JPAProvider provider;
	private AutenticacaoServico autenticacao;
	private CadastroFuncionarioServico cadastro;
	private Long funcionarioCriadoId;

	@BeforeEach
	public void preparar() {
		provider = new JPAProvider();
		provider.inicializar();

		autenticacao = new AutenticacaoServico(provider);
		cadastro = new CadastroFuncionarioServico(provider);
	}

	@Test
	public void deveCadastrarFuncionarioEAutenticarNoMuseuEscolhido() {
		UsuarioAutenticado admin = autenticarAdministrador();
		Long museuId = buscarIdMuseuDaLoucura();
		String loginAna = "ana-it-" + UUID.randomUUID();

		DadosCadastroFuncionario dados = new DadosCadastroFuncionario(NOME_ANA, CPF_ANA, museuId, loginAna, SENHA_ANA);

		funcionarioCriadoId = cadastro.cadastrar(admin, dados);
		assertNotNull(funcionarioCriadoId);

		UsuarioAutenticado ana = autenticacao.autenticar(loginAna, SENHA_ANA)
				.orElseThrow(() -> new AssertionError("A funcionária cadastrada deveria conseguir entrar."));

		assertEquals(PerfilUsuario.FUNCIONARIO, ana.perfil());
		assertEquals(museuId, ana.museuId());
	}

	@Test
	public void deveImpedirQueFuncionarioCadastreOutroNoProprioMuseu() {
		UsuarioAutenticado admin = autenticarAdministrador();
		Long museuId = buscarIdMuseuDaLoucura();
		String loginAna = "ana-it-" + UUID.randomUUID();

		DadosCadastroFuncionario dadosAna = new DadosCadastroFuncionario(NOME_ANA, CPF_ANA, museuId, loginAna,
				SENHA_ANA);

		funcionarioCriadoId = cadastro.cadastrar(admin, dadosAna);

		UsuarioAutenticado ana = autenticacao.autenticar(loginAna, SENHA_ANA)
				.orElseThrow(() -> new AssertionError("Ana deveria conseguir entrar."));

		String loginBruno = "bruno-it-" + UUID.randomUUID();
		DadosCadastroFuncionario dadosBruno = new DadosCadastroFuncionario(NOME_BRUNO, CPF_BRUNO, museuId, loginBruno,
				SENHA_BRUNO);

		assertThrows(SecurityException.class, () -> cadastro.cadastrar(ana, dadosBruno));
		verificarLoginDisponivel(loginBruno);
	}

	@Test
	public void deveRecusarCpfDuplicadoSemCriarContaParaONovoLogin() {
		UsuarioAutenticado admin = autenticarAdministrador();
		Long museuId = buscarIdMuseuDaLoucura();

		DadosCadastroFuncionario primeiroCadastro = new DadosCadastroFuncionario(NOME_ANA, CPF_ANA, museuId,
				"ana-it-" + UUID.randomUUID(), SENHA_ANA);

		funcionarioCriadoId = cadastro.cadastrar(admin, primeiroCadastro);

		String novoLogin = "ana-segundo-it-" + UUID.randomUUID();
		DadosCadastroFuncionario segundoCadastro = new DadosCadastroFuncionario(NOME_ANA, CPF_ANA_SEM_PONTUACAO,
				museuId, novoLogin, SENHA_ANA);

		IllegalArgumentException erro = assertThrows(IllegalArgumentException.class,
				() -> cadastro.cadastrar(admin, segundoCadastro));

		assertEquals("Já existe um funcionário com este CPF.", erro.getMessage());
		verificarLoginDisponivel(novoLogin);
	}

	@Test
	public void deveRecusarCadastroComLoginDoAdministrador() {
		UsuarioAutenticado admin = autenticarAdministrador();

		DadosCadastroFuncionario dadosBruno = new DadosCadastroFuncionario(NOME_BRUNO, CPF_BRUNO,
				buscarIdMuseuDaLoucura(), "all", SENHA_BRUNO);

		IllegalArgumentException erro = assertThrows(IllegalArgumentException.class,
				() -> cadastro.cadastrar(admin, dadosBruno));

		assertEquals("Este login já está em uso.", erro.getMessage());
		assertEquals(admin, autenticarAdministrador());
	}

	@Test
	public void deveRecusarMuseuInexistenteSemCriarConta() {
		UsuarioAutenticado admin = autenticarAdministrador();
		Long museuInexistenteId = Long.MAX_VALUE;
		String loginBruno = "bruno-it-" + UUID.randomUUID();

		DadosCadastroFuncionario dadosBruno = new DadosCadastroFuncionario(NOME_BRUNO, CPF_BRUNO, museuInexistenteId,
				loginBruno, SENHA_BRUNO);

		IllegalArgumentException erro = assertThrows(IllegalArgumentException.class,
				() -> cadastro.cadastrar(admin, dadosBruno));

		assertEquals("Museu não encontrado.", erro.getMessage());
		verificarLoginDisponivel(loginBruno);
	}

	private UsuarioAutenticado autenticarAdministrador() {
		return autenticacao.autenticar("all", "123").orElseThrow(
				() -> new AssertionError("O administrador deveria conseguir entrar com a senha original."));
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

	private void verificarLoginDisponivel(String login) {
		EntityManager manager = provider.getEntityManager();

		try {
			UsuarioDAO usuarioDAO = new UsuarioDAO(manager);
			assertTrue(usuarioDAO.buscarPorLogin(login).isEmpty(),
					"A tentativa recusada deveria deixar o login disponível.");
		} finally {
			manager.close();
		}
	}

	@AfterEach
	public void encerrar() {
		try {
			if (funcionarioCriadoId != null) {
				removerFuncionarioCriado();
			}
		} finally {
			provider.encerrar();
		}
	}

	private void removerFuncionarioCriado() {
		EntityManager manager = provider.getEntityManager();

		try {
			EntityTransaction transacao = manager.getTransaction();
			transacao.begin();

			try {
				Funcionario funcionario = manager.find(Funcionario.class, funcionarioCriadoId);
				Usuario usuario = funcionario.getUsuario();

				manager.remove(funcionario);
				manager.flush();
				manager.remove(usuario);

				transacao.commit();
			} finally {
				if (transacao.isActive()) {
					transacao.rollback();
				}
			}
		} finally {
			manager.close();
		}
	}
}//class CadastroFuncionarioServicoIT