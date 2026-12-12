package museu.servico;

import java.util.Optional;

import javax.enterprise.context.ApplicationScoped;
import javax.inject.Inject;
import javax.persistence.EntityManager;

import org.mindrot.jbcrypt.BCrypt;

import museu.dao.UsuarioDAO;
import museu.dto.UsuarioAutenticado;
import museu.modelo.PerfilUsuario;
import museu.modelo.Usuario;
import museu.util.JPAProvider;

@ApplicationScoped
public class AutenticacaoServico {

	private JPAProvider provider;

	protected AutenticacaoServico() {
	}

	@Inject
	public AutenticacaoServico(JPAProvider provider) {
		this.provider = provider;
	}

	public Optional<UsuarioAutenticado> autenticar(String login, String senha) {
		if (login == null || login.isBlank() || senha == null || senha.isEmpty()) {
			return Optional.empty();
		}

		EntityManager manager = provider.getEntityManager();

		try {
			UsuarioDAO dao = new UsuarioDAO(manager);
			Optional<Usuario> encontrado = dao.buscarPorLogin(login.strip());

			if (encontrado.isEmpty()) {
				return Optional.empty();
			}

			Usuario usuario = encontrado.get();

			if (!BCrypt.checkpw(senha, usuario.getSenhaHash())) {
				return Optional.empty();
			}

			Long museuId = null;

			if (usuario.getPerfil() == PerfilUsuario.FUNCIONARIO) {
				Optional<Long> museuVinculado = dao.buscarMuseuIdDoFuncionario(usuario.getId());

				if (museuVinculado.isEmpty()) {
					return Optional.empty();
				}

				museuId = museuVinculado.get();
			}

			return Optional.of(new UsuarioAutenticado(usuario.getId(), usuario.getPerfil(), museuId));
		} finally {
			manager.close();
		}
	}
	
}//class AutenticacaoServico.