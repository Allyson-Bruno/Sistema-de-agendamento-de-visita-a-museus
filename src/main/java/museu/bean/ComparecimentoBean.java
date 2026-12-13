package museu.bean;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.List;

import javax.annotation.PostConstruct;
import javax.faces.context.FacesContext;
import javax.faces.model.SelectItem;
import javax.faces.view.ViewScoped;
import javax.inject.Inject;
import javax.inject.Named;
import javax.persistence.EntityManager;

import museu.dao.DaoGenerico;
import museu.dao.HorarioMuseuDAO;
import museu.dto.UsuarioAutenticado;
import museu.modelo.Museu;
import museu.modelo.PerfilUsuario;
import museu.servico.ConsultaMuseuServico;
import museu.util.JPAProvider;

import java.util.logging.Level;
import java.util.logging.Logger;

import javax.faces.application.FacesMessage;
import javax.persistence.PersistenceException;

import museu.dto.VisitanteSessao;
import museu.servico.ComparecimentoServico;

@Named
@ViewScoped
public class ComparecimentoBean implements Serializable {

	private static final long serialVersionUID = 1L;

	@Inject
	private JPAProvider provider;

	@Inject
	private ConsultaMuseuServico consultaMuseuServico;

	private Long museuId;
	private String nomeMuseuFuncionario;
	private List<SelectItem> museus = List.of();

	private LocalDate dataVisita;
	private Long horarioId;
	private List<SelectItem> horarios = List.of();

	private static final Logger LOGGER = Logger.getLogger(ComparecimentoBean.class.getName());

	@Inject
	private ComparecimentoServico comparecimentoServico;

	private List<VisitanteSessao> visitantes = List.of();
	private boolean consultaRealizada;

	@PostConstruct
	public void preparar() {

		UsuarioAutenticado usuario = getUsuarioAutenticado();

		if (usuario == null) {
			return;
		}

		if (usuario.perfil() == PerfilUsuario.ADMIN) {
			carregarMuseus();
			return;
		}

		consultaMuseuServico.buscarMuseuPermitido(usuario, usuario.museuId()).ifPresent(museu -> {
			museuId = museu.getId();
			nomeMuseuFuncionario = museu.getNome();
			carregarHorarios();
		});
	}

	private void carregarMuseus() {
		EntityManager manager = provider.getEntityManager();

		try {
			museus = new DaoGenerico<>(manager, Museu.class).listarTodos().stream()
					.map(museu -> new SelectItem(museu.getId(), museu.getNome())).toList();
		} finally {
			manager.close();
		}
	}

	public void carregarHorarios() {
		limparConsulta();
		horarioId = null;
		horarios = List.of();

		UsuarioAutenticado usuario = getUsuarioAutenticado();

		if (usuario == null || !usuario.podeAcessarMuseu(museuId)) {
			return;
		}

		EntityManager manager = provider.getEntityManager();

		try {
			HorarioMuseuDAO dao = new HorarioMuseuDAO(manager);

			horarios = dao.listarPorMuseu(museuId).stream()
					.map(horario -> new SelectItem(horario.getId(), horario.getHoraInicio().toString())).toList();
		} finally {
			manager.close();
		}
	}

	public void consultar() {
		limparConsulta();

		try {
			visitantes = comparecimentoServico.listarVisitantes(getUsuarioAutenticado(), museuId, dataVisita,
					horarioId);

			consultaRealizada = true;

		} catch (IllegalArgumentException | SecurityException e) {
			exibirMensagem(FacesMessage.SEVERITY_WARN, e.getMessage());

		} catch (PersistenceException e) {
			LOGGER.log(Level.WARNING, "Falha ao consultar os visitantes da sessão.", e);
			exibirMensagem(FacesMessage.SEVERITY_ERROR, "Não foi possível consultar os visitantes. Tente novamente.");
		}
	}

	public void marcarComparecimento(Long participacaoId, boolean compareceu) {
		try {
			comparecimentoServico.registrarComparecimento(getUsuarioAutenticado(), participacaoId, compareceu);

		} catch (IllegalArgumentException | SecurityException e) {
			exibirMensagem(FacesMessage.SEVERITY_WARN, e.getMessage());
			return;

		} catch (PersistenceException e) {
			LOGGER.log(Level.WARNING, "Falha ao registrar o comparecimento.", e);
			exibirMensagem(FacesMessage.SEVERITY_ERROR,
					"Não foi possível registrar o comparecimento. Consulte a sessão novamente.");
			return;
		}

		String mensagem = compareceu ? "Presença registrada." : "Ausência registrada.";
		exibirMensagem(FacesMessage.SEVERITY_INFO, mensagem);
		consultar();
	}

	public void limparConsulta() {
		visitantes = List.of();
		consultaRealizada = false;
	}

	public String descricaoSituacao(Boolean compareceu) {
		if (compareceu == null) {
			return "Pendente";
		}

		return compareceu ? "Compareceu" : "Não compareceu";
	}

	private void exibirMensagem(FacesMessage.Severity gravidade, String texto) {
		FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(gravidade, texto, null));
	}

	public List<VisitanteSessao> getVisitantes() {
		return visitantes;
	}

	public boolean isConsultaRealizada() {
		return consultaRealizada;
	}

	private UsuarioAutenticado getUsuarioAutenticado() {
		Object usuario = FacesContext.getCurrentInstance().getExternalContext().getSessionMap()
				.get(LoginBean.USUARIO_NA_SESSAO);

		return usuario instanceof UsuarioAutenticado autenticado ? autenticado : null;
	}

	public boolean isAdministrador() {
		UsuarioAutenticado usuario = getUsuarioAutenticado();
		return usuario != null && usuario.perfil() == PerfilUsuario.ADMIN;
	}

	public Long getMuseuId() {
		return museuId;
	}

	public void setMuseuId(Long museuId) {
		this.museuId = museuId;
	}

	public String getNomeMuseuFuncionario() {
		return nomeMuseuFuncionario;
	}

	public List<SelectItem> getMuseus() {
		return museus;
	}

	public LocalDate getDataVisita() {
		return dataVisita;
	}

	public void setDataVisita(LocalDate dataVisita) {
		this.dataVisita = dataVisita;
	}

	public Long getHorarioId() {
		return horarioId;
	}

	public void setHorarioId(Long horarioId) {
		this.horarioId = horarioId;
	}

	public List<SelectItem> getHorarios() {
		return horarios;
	}

}// class ComparecimentoBean.