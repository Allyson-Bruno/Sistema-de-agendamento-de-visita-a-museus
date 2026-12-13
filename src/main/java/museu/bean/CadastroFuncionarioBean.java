package museu.bean;

import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.annotation.PostConstruct;
import javax.enterprise.context.RequestScoped;
import javax.faces.application.FacesMessage;
import javax.faces.context.FacesContext;
import javax.faces.model.SelectItem;
import javax.inject.Inject;
import javax.inject.Named;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceException;

import museu.dao.DaoGenerico;
import museu.dto.DadosCadastroFuncionario;
import museu.dto.UsuarioAutenticado;
import museu.modelo.Museu;
import museu.servico.CadastroFuncionarioServico;
import museu.util.JPAProvider;

@Named
@RequestScoped
public class CadastroFuncionarioBean {

	private static final Logger LOGGER = Logger.getLogger(CadastroFuncionarioBean.class.getName());

	@Inject
	private JPAProvider provider;

	@Inject
	private CadastroFuncionarioServico cadastroServico;

	private List<SelectItem> museus;
	private String nome;
	private String cpf;
	private Long museuId;
	private String login;
	private String senha;

	@PostConstruct
	public void carregarMuseus() {
		EntityManager manager = provider.getEntityManager();

		try {
			museus = new DaoGenerico<>(manager, Museu.class).listarTodos().stream()
					.map(museu -> new SelectItem(museu.getId(), museu.getNome())).toList();
		} finally {
			manager.close();
		}
	}

	public void cadastrar() {
		FacesContext contexto = FacesContext.getCurrentInstance();
		Object usuarioNaSessao = contexto.getExternalContext().getSessionMap().get(LoginBean.USUARIO_NA_SESSAO);

		try {
			if (!(usuarioNaSessao instanceof UsuarioAutenticado solicitante)) {
				mensagem(FacesMessage.SEVERITY_WARN, "Entre novamente para cadastrar.");
				return;
			}

			DadosCadastroFuncionario dados = new DadosCadastroFuncionario(nome, cpf, museuId, login, senha);

			cadastroServico.cadastrar(solicitante, dados);

			nome = null;
			cpf = null;
			museuId = null;
			login = null;
			mensagem(FacesMessage.SEVERITY_INFO, "Funcionário cadastrado com sucesso.");

		} catch (SecurityException e) {
			mensagem(FacesMessage.SEVERITY_WARN, e.getMessage());

		} catch (IllegalArgumentException e) {
			mensagem(FacesMessage.SEVERITY_WARN, mensagemValidacao(e.getMessage()));

		} catch (PersistenceException e) {
			LOGGER.log(Level.WARNING, "Falha ao cadastrar funcionário.", e);
			mensagem(FacesMessage.SEVERITY_ERROR,
					"Não foi possível concluir o cadastro. Confira os dados e tente novamente.");
		} finally {
			senha = null;
		}
	}

	private String mensagemValidacao(String motivo) {
		return switch (motivo) {
		case "DADOS_AUSENTES" -> "Informe os dados do funcionário.";
		case "NOME_INVALIDO" -> "Informe um nome com até 120 caracteres.";
		case "CPF_INVALIDO" -> "Informe um CPF válido.";
		case "MUSEU_INVALIDO" -> "Selecione um museu.";
		case "LOGIN_INVALIDO" -> "Informe um login com até 60 caracteres.";
		case "SENHA_INVALIDA" -> "Informe a senha.";
		default -> motivo;
		};
	}

	private void mensagem(FacesMessage.Severity gravidade, String texto) {
		FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(gravidade, texto, null));
	}

	public List<SelectItem> getMuseus() {
		return museus;
	}

	public String getNome() {
		return nome;
	}

	public void setNome(String nome) {
		this.nome = nome;
	}

	public String getCpf() {
		return cpf;
	}

	public void setCpf(String cpf) {
		this.cpf = cpf;
	}

	public Long getMuseuId() {
		return museuId;
	}

	public void setMuseuId(Long museuId) {
		this.museuId = museuId;
	}

	public String getLogin() {
		return login;
	}

	public void setLogin(String login) {
		this.login = login;
	}

	public String getSenha() {
		return senha;
	}

	public void setSenha(String senha) {
		this.senha = senha;
	}
	
}//class CadastroFuncionarioBean.