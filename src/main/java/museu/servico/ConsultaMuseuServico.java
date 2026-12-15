package museu.servico;

import java.util.List;
import java.util.Optional;

import javax.enterprise.context.ApplicationScoped;
import javax.inject.Inject;
import javax.persistence.EntityManager;

import museu.dao.DaoGenerico;
import museu.dao.HorarioMuseuDAO;
import museu.dto.DadosMuseu;
import museu.dto.MuseuComHorarios;
import museu.dto.UsuarioAutenticado;
import museu.modelo.Museu;
import museu.util.JPAProvider;

@ApplicationScoped
public class ConsultaMuseuServico {

	private JPAProvider provider;

	protected ConsultaMuseuServico() {
	}

	@Inject
	public ConsultaMuseuServico(JPAProvider provider) {
		this.provider = provider;
	}

	public Optional<Museu> buscarMuseuPermitido(UsuarioAutenticado usuario, Long museuSolicitadoId) {

		if (usuario == null || !usuario.podeAcessarMuseu(museuSolicitadoId)) {
			return Optional.empty();
		}

		EntityManager manager = provider.getEntityManager();

		try {
			Museu museu = manager.find(Museu.class, museuSolicitadoId);
			return Optional.ofNullable(museu);
		} finally {
			manager.close();
		}
	}

	public List<DadosMuseu> listarMuseus() {
		EntityManager manager = provider.getEntityManager();

		try {
			DaoGenerico<Museu> dao = new DaoGenerico<>(manager, Museu.class);

			return dao.listarTodos().stream().map(this::paraDadosMuseu).toList();
		} finally {
			manager.close();
		}
	}

	public Optional<DadosMuseu> buscarPorId(Long id) {
		EntityManager manager = provider.getEntityManager();

		try {
			Museu museu = manager.find(Museu.class, id);
			return Optional.ofNullable(museu).map(this::paraDadosMuseu);
		} finally {
			manager.close();
		}
	}

	private DadosMuseu paraDadosMuseu(Museu museu) {
		return new DadosMuseu(museu.getId(), museu.getNome(), museu.getCapacidadePorHorario());
	}

	public List<MuseuComHorarios> listarMuseusComHorarios() {
		EntityManager manager = provider.getEntityManager();

		try {
			HorarioMuseuDAO dao = new HorarioMuseuDAO(manager);
			return dao.listarMuseusComHorarios();
		} finally {
			manager.close();
		}
	}

}// class ConsultaMuseuServico.