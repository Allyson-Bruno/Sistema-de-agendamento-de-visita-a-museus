package museu.servico;

import java.time.LocalDate;

import javax.enterprise.context.ApplicationScoped;
import javax.inject.Inject;
import javax.persistence.EntityManager;

import museu.dao.PessoaAgendadaDAO;
import museu.dto.ResumoDiario;
import museu.dto.UsuarioAutenticado;
import museu.modelo.Museu;
import museu.util.JPAProvider;

@ApplicationScoped
public class RelatorioDiarioServico {

	private JPAProvider provider;

	protected RelatorioDiarioServico() {
	}

	@Inject
	public RelatorioDiarioServico(JPAProvider provider) {
		this.provider = provider;
	}

	public ResumoDiario consultar(UsuarioAutenticado usuario, Long museuId, LocalDate dataVisita) {

		if (usuario == null || usuario.usuarioId() == null) {
			throw new SecurityException("Entre no sistema para consultar o relatório.");
		}

		if (museuId == null || dataVisita == null) {
			throw new IllegalArgumentException("Selecione o museu e a data da visita.");
		}

		if (!usuario.podeAcessarMuseu(museuId)) {
			throw new SecurityException("Você não tem permissão para consultar o relatório deste museu.");
		}

		EntityManager manager = provider.getEntityManager();

		try {
			PessoaAgendadaDAO dao = new PessoaAgendadaDAO(manager);
			return dao.consultarResumoDiario(museuId, dataVisita);
		} finally {
			manager.close();
		}
	}
	
	public ResumoDiario consultarResumoPublico(Long museuId, LocalDate dataVisita) {
	    EntityManager manager = provider.getEntityManager();

	    try {
	        if (manager.find(Museu.class, museuId) == null) {
	            throw new IllegalArgumentException("Museu não encontrado.");
	        }

	        PessoaAgendadaDAO dao = new PessoaAgendadaDAO(manager);
	        return dao.consultarResumoDiario(museuId, dataVisita);
	    } finally {
	        manager.close();
	    }
	}
	
}//class RelatorioDiarioServico.