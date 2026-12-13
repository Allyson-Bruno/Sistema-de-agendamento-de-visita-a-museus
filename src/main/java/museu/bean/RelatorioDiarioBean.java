package museu.bean;

import java.io.IOException;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.annotation.PostConstruct;
import javax.faces.application.FacesMessage;
import javax.faces.context.ExternalContext;
import javax.faces.context.FacesContext;
import javax.faces.model.SelectItem;
import javax.faces.view.ViewScoped;
import javax.inject.Inject;
import javax.inject.Named;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceException;

import museu.dao.DaoGenerico;
import museu.dto.ResumoDiario;
import museu.dto.UsuarioAutenticado;
import museu.modelo.Museu;
import museu.modelo.PerfilUsuario;
import museu.servico.ConsultaMuseuServico;
import museu.servico.RelatorioDiarioPdf;
import museu.servico.RelatorioDiarioServico;
import museu.util.JPAProvider;

@Named
@ViewScoped
public class RelatorioDiarioBean implements Serializable {

	private static final long serialVersionUID = 1L;

	private static final Logger LOGGER = Logger.getLogger(RelatorioDiarioBean.class.getName());

	@Inject
	private JPAProvider provider;

	@Inject
	private ConsultaMuseuServico consultaMuseuServico;

	@Inject
	private RelatorioDiarioServico relatorioServico;

	private List<SelectItem> museus = List.of();
	private String nomeMuseuFuncionario;
	private Long museuId;
	private LocalDate dataVisita;
	private ResumoDiario resumo;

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

	public void consultar() {
		limparResumo();

		try {
			resumo = relatorioServico.consultar(getUsuarioAutenticado(), museuId, dataVisita);

		} catch (IllegalArgumentException | SecurityException e) {
			exibirMensagem(FacesMessage.SEVERITY_WARN, e.getMessage());

		} catch (PersistenceException e) {
			LOGGER.log(Level.WARNING, "Falha ao consultar o relatório diário.", e);
			exibirMensagem(FacesMessage.SEVERITY_ERROR, "Não foi possível consultar o relatório. Tente novamente.");
		}
	}

	public void baixarPdf() throws IOException {
		if (resumo == null || museuId == null || dataVisita == null) {
			exibirMensagem(FacesMessage.SEVERITY_WARN, "Consulte o relatório antes de baixar o PDF.");
			return;
		}

		byte[] pdf;

		try {
			var museuPermitido = consultaMuseuServico.buscarMuseuPermitido(getUsuarioAutenticado(), museuId);

			if (museuPermitido.isEmpty()) {
				limparResumo();
				exibirMensagem(FacesMessage.SEVERITY_WARN, "Este museu está indisponível para a sua conta.");
				return;
			}

			String nomeMuseu = museuPermitido.get().getNome();

			RelatorioDiarioPdf gerador = new RelatorioDiarioPdf();
			pdf = gerador.gerar(nomeMuseu, dataVisita, resumo);

		} catch (IOException | PersistenceException e) {
			LOGGER.log(Level.WARNING, "Falha ao preparar o PDF do relatório diário.", e);
			exibirMensagem(FacesMessage.SEVERITY_ERROR, "Não foi possível gerar o PDF. Tente novamente.");
			return;
		}

		String nomeArquivo = "relatorio-museu-" + museuId + "-" + dataVisita + ".pdf";

		FacesContext contexto = FacesContext.getCurrentInstance();
		ExternalContext externo = contexto.getExternalContext();

		externo.setResponseContentType("application/pdf");
		externo.setResponseContentLength(pdf.length);
		externo.setResponseHeader("Content-Disposition", "attachment; filename=\"" + nomeArquivo + "\"");

		contexto.responseComplete();
		externo.getResponseOutputStream().write(pdf);
	}

	public void limparResumo() {
		resumo = null;
	}

	private UsuarioAutenticado getUsuarioAutenticado() {
		Object usuario = FacesContext.getCurrentInstance().getExternalContext().getSessionMap()
				.get(LoginBean.USUARIO_NA_SESSAO);

		return usuario instanceof UsuarioAutenticado autenticado ? autenticado : null;
	}

	private void exibirMensagem(FacesMessage.Severity gravidade, String texto) {
		FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(gravidade, texto, null));
	}

	public boolean isAdministrador() {
		UsuarioAutenticado usuario = getUsuarioAutenticado();
		return usuario != null && usuario.perfil() == PerfilUsuario.ADMIN;
	}

	public List<SelectItem> getMuseus() {
		return museus;
	}

	public String getNomeMuseuFuncionario() {
		return nomeMuseuFuncionario;
	}

	public Long getMuseuId() {
		return museuId;
	}

	public void setMuseuId(Long museuId) {
		if (!Objects.equals(this.museuId, museuId)) {
			limparResumo();
		}

		this.museuId = museuId;
	}

	public LocalDate getDataVisita() {
		return dataVisita;
	}

	public void setDataVisita(LocalDate dataVisita) {
		if (!Objects.equals(this.dataVisita, dataVisita)) {
			limparResumo();
		}

		this.dataVisita = dataVisita;
	}

	public ResumoDiario getResumo() {
		return resumo;
	}

}// class RelatorioDiarioBean.