package museu.dao;

import javax.persistence.EntityManager;

import museu.modelo.Funcionario;

public class FuncionarioDAO extends DaoGenerico<Funcionario> {

	private final EntityManager manager;

	public FuncionarioDAO(EntityManager manager) {
		super(manager, Funcionario.class);
		this.manager = manager;
	}

	public boolean existePorCpf(String cpfNormalizado) {
		Long quantidade = manager.createQuery("""
				SELECT COUNT(f)
				FROM Funcionario f
				WHERE f.cpf = :cpf
				""", Long.class).setParameter("cpf", cpfNormalizado).getSingleResult();

		return quantidade > 0;
	}
	
}//class FuncionarioDAO.