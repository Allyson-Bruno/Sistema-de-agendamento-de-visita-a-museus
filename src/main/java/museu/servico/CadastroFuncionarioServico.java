package museu.servico;

import javax.enterprise.context.ApplicationScoped;
import javax.inject.Inject;
import javax.persistence.EntityManager;
import javax.persistence.EntityTransaction;

import org.mindrot.jbcrypt.BCrypt;

import museu.dao.FuncionarioDAO;
import museu.dao.UsuarioDAO;
import museu.dto.DadosCadastroFuncionario;
import museu.dto.UsuarioAutenticado;
import museu.modelo.Funcionario;
import museu.modelo.Museu;
import museu.modelo.PerfilUsuario;
import museu.modelo.Usuario;
import museu.util.JPAProvider;
import museu.validacao.FuncionarioValidacao;
import museu.validacao.PessoaAgendadaValidacao;

@ApplicationScoped
public class CadastroFuncionarioServico {

	private JPAProvider provider;

	protected CadastroFuncionarioServico() {
	}

	@Inject
	public CadastroFuncionarioServico(JPAProvider provider) {
		this.provider = provider;
	}

	public Long cadastrar(UsuarioAutenticado solicitante, DadosCadastroFuncionario dados) {
		if (solicitante == null || solicitante.usuarioId() == null || solicitante.perfil() != PerfilUsuario.ADMIN) {
			throw new SecurityException("Somente o administrador pode cadastrar funcionários.");
		}

		FuncionarioValidacao.Resultado resultado = FuncionarioValidacao.verificarCadastro(dados);

		if (resultado != FuncionarioValidacao.Resultado.VALIDO) {
			throw new IllegalArgumentException(resultado.name());
		}

		EntityManager manager = provider.getEntityManager();

		try {
			EntityTransaction transacao = manager.getTransaction();

			try {
				transacao.begin();
				Funcionario funcionario = gravarFuncionario(manager, dados);
				transacao.commit();

				return funcionario.getId();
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

	private Funcionario gravarFuncionario(EntityManager manager, DadosCadastroFuncionario dados) {
		Museu museu = manager.find(Museu.class, dados.museuId());

		if (museu == null) {
			throw new IllegalArgumentException("Museu não encontrado.");
		}

		String login = dados.login().strip();
		String cpf = PessoaAgendadaValidacao.normalizarCpf(dados.cpf());

		UsuarioDAO usuarioDAO = new UsuarioDAO(manager);
		FuncionarioDAO funcionarioDAO = new FuncionarioDAO(manager);

		if (usuarioDAO.buscarPorLogin(login).isPresent()) {
			throw new IllegalArgumentException("Este login já está em uso.");
		}

		if (funcionarioDAO.existePorCpf(cpf)) {
			throw new IllegalArgumentException("Já existe um funcionário com este CPF.");
		}

		String senhaHash = BCrypt.hashpw(dados.senha(), BCrypt.gensalt(12));

		Usuario usuario = new Usuario(login, senhaHash, PerfilUsuario.FUNCIONARIO);
		usuarioDAO.adicionar(usuario);

		Funcionario funcionario = new Funcionario(dados.nome().strip(), cpf, museu, usuario);
		funcionarioDAO.adicionar(funcionario);

		return funcionario;
	}

}// class CadastroFuncionarioServico.