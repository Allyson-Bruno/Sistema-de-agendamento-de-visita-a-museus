package museu.bean;

import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.enterprise.context.RequestScoped;
import javax.faces.application.FacesMessage;
import javax.faces.context.ExternalContext;
import javax.faces.context.FacesContext;
import javax.inject.Inject;
import javax.inject.Named;
import javax.persistence.PersistenceException;
import javax.servlet.http.HttpServletRequest;

import museu.dto.UsuarioAutenticado;
import museu.servico.AutenticacaoServico;

@Named
@RequestScoped
public class LoginBean {

	public static final String USUARIO_NA_SESSAO = "usuarioAutenticado";

	private static final Logger LOGGER = Logger.getLogger(LoginBean.class.getName());

	@Inject
	private AutenticacaoServico autenticacaoServico;

	private String login;
	private String senha;

	public String entrar() {
		FacesContext contexto = FacesContext.getCurrentInstance();

		try {
			Optional<UsuarioAutenticado> resultado = autenticacaoServico.autenticar(login, senha);

			if (resultado.isEmpty()) {
				contexto.addMessage(null,
						new FacesMessage(FacesMessage.SEVERITY_WARN, "Login ou senha inválidos.", null));
				return null;
			}

			ExternalContext externo = contexto.getExternalContext();
			HttpServletRequest requisicao = (HttpServletRequest) externo.getRequest();

			requisicao.getSession(true);
			requisicao.changeSessionId();
			externo.getSessionMap().put(USUARIO_NA_SESSAO, resultado.get());

			return "/admin/inicio?faces-redirect=true";

		} catch (PersistenceException e) {
			LOGGER.log(Level.WARNING, "Falha ao consultar o usuário no login.", e);
			contexto.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR,
					"Não foi possível realizar o login. Tente novamente.", null));
			return null;
		} finally {
			senha = null;
		}
	}

	public String sair() {
		FacesContext.getCurrentInstance().getExternalContext().invalidateSession();

		return "/login?faces-redirect=true";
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
	
}//class LoginBean.