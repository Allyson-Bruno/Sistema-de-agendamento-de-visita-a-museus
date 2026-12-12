package museu.dao;

import java.util.Optional;

import javax.persistence.EntityManager;

import museu.modelo.Usuario;

public class UsuarioDAO extends DaoGenerico<Usuario> {

	private final EntityManager manager;

	public UsuarioDAO(EntityManager manager) {
		super(manager, Usuario.class);
		this.manager = manager;
	}

	public Optional<Usuario> buscarPorLogin(String login) {
		return manager.createQuery("""
				SELECT u
				FROM Usuario u
				WHERE u.login = :login
				""", Usuario.class).setParameter("login", login).getResultList().stream().findFirst();
	}

	public Optional<Long> buscarMuseuIdDoFuncionario(Long usuarioId) {
		return manager.createQuery("""
				SELECT f.museu.id
				FROM Funcionario f
				WHERE f.usuario.id = :usuarioId
				""", Long.class).setParameter("usuarioId", usuarioId).getResultList().stream().findFirst();
	}
	
}//class UsuarioDAO.