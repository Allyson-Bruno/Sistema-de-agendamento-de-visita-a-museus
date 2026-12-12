package museu.bean;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.faces.application.FacesMessage;
import javax.faces.context.FacesContext;
import javax.faces.view.ViewScoped;
import javax.inject.Inject;
import javax.inject.Named;
import javax.mail.MessagingException;
import javax.persistence.PersistenceException;

import museu.dto.DadosComprovante;
import museu.dto.DadosVisitante;
import museu.dto.ParticipanteCancelamento;
import museu.servico.AgendamentoServico;
import museu.servico.EmailServico;

@Named
@ViewScoped
public class CancelamentoBean implements Serializable {

	private static final long serialVersionUID = 1L;

	@Inject
	private AgendamentoServico agendamentoServico;

	@Inject
	private EmailServico emailServico;

	private static final Logger LOGGER = Logger.getLogger(CancelamentoBean.class.getName());

	private UUID codigoLocalizado;
	private String emailLocalizado;

	private String codigoInformado;
	private String emailInformado;

	private List<ParticipanteCancelamento> participantes = new ArrayList<>();

	public void buscarReserva() {

		participantes.clear();

		codigoLocalizado = null;
		emailLocalizado = null;

		if (codigoInformado == null || codigoInformado.isBlank() || emailInformado == null
				|| emailInformado.isBlank()) {
			avisar("Informe o código de confirmação e o e-mail do responsável.");
			return;
		}

		String textoCodigo = codigoInformado.strip();
		UUID codigo;

		try {
			codigo = UUID.fromString(textoCodigo);
		} catch (IllegalArgumentException e) {
			avisar("Informe um código de confirmação válido.");
			return;
		}

		if (!codigo.toString().equalsIgnoreCase(textoCodigo)) {
			avisar("Informe um código de confirmação válido.");
			return;
		}

		try {
			participantes.addAll(agendamentoServico.buscarParticipantesParaCancelamento(codigo, emailInformado));
		} catch (PersistenceException e) {
			LOGGER.log(Level.WARNING, "Falha ao consultar reserva para cancelamento.", e);
			avisar("Não foi possível consultar a reserva. Tente novamente.");
			return;
		}

		if (participantes.isEmpty()) {
			avisar("Nenhuma reserva encontrada para o código e o e-mail informados.");
			return;
		}

		codigoLocalizado = codigo;
		emailLocalizado = emailInformado.strip();
	}

	public void cancelarParticipante() {
		FacesContext contexto = FacesContext.getCurrentInstance();

		String idInformado = contexto.getExternalContext().getRequestParameterMap().get("participacaoId");

		if (codigoLocalizado == null || idInformado == null) {
			avisar("Busque a reserva novamente.");
			return;
		}

		DadosComprovante resultado;

		try {
			Long participacaoId = Long.valueOf(idInformado);

			resultado = agendamentoServico.cancelarParticipante(codigoLocalizado, emailLocalizado, participacaoId);

			List<String> cpfsRestantes = resultado.visitantes().stream().map(DadosVisitante::cpf).toList();

			participantes.removeIf(participante -> !cpfsRestantes.contains(participante.cpf()));

		} catch (IllegalArgumentException e) {
			participantes.clear();
			codigoLocalizado = null;
			emailLocalizado = null;
			avisar("A reserva ou a participação não foi localizada. Faça uma nova busca.");
			return;

		} catch (PersistenceException e) {
			LOGGER.log(Level.WARNING, "Falha ao cancelar participação.", e);
			avisar("Não foi possível confirmar o cancelamento. Consulte novamente a reserva.");
			return;
		}

		if (resultado.visitantes().isEmpty()) {
			participantes.clear();
			codigoLocalizado = null;
			emailLocalizado = null;
			informar("O último visitante foi removido e a reserva foi cancelada.");
		} else {
			informar("Visitante removido. A reserva mantém o mesmo código.");
		}

		notificarCancelamento(resultado);
	}

	public void cancelarGrupo() {
		if (codigoLocalizado == null || emailLocalizado == null) {
			avisar("Busque a reserva novamente.");
			return;
		}

		DadosComprovante resultado;

		try {
			resultado = agendamentoServico.cancelarGrupo(codigoLocalizado, emailLocalizado);

		} catch (IllegalArgumentException e) {
			participantes.clear();
			codigoLocalizado = null;
			emailLocalizado = null;
			avisar("A reserva não foi localizada. Faça uma nova busca.");
			return;

		} catch (PersistenceException e) {
			LOGGER.log(Level.WARNING, "Falha ao cancelar o grupo.", e);
			avisar("Não foi possível confirmar o cancelamento. Consulte novamente a reserva.");
			return;
		}

		participantes.clear();
		codigoLocalizado = null;
		emailLocalizado = null;

		informar("A reserva de todo o grupo foi cancelada.");
		notificarCancelamento(resultado);
	}

	private void notificarCancelamento(DadosComprovante resultado) {
		try {
			emailServico.enviarCancelamento(resultado);

		} catch (MessagingException | RuntimeException e) {
			LOGGER.log(Level.WARNING, "Falha ao enviar o e-mail de cancelamento.", e);
			avisar("O cancelamento foi concluído, mas o envio do e-mail falhou.");
		}
	}

	private void informar(String texto) {
		FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(FacesMessage.SEVERITY_INFO, texto, null));
	}

	private void avisar(String texto) {
		FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(FacesMessage.SEVERITY_WARN, texto, null));
	}

	public String getCodigoInformado() {
		return codigoInformado;
	}

	public void setCodigoInformado(String codigoInformado) {
		this.codigoInformado = codigoInformado;
	}

	public String getEmailInformado() {
		return emailInformado;
	}

	public void setEmailInformado(String emailInformado) {
		this.emailInformado = emailInformado;
	}

	public List<ParticipanteCancelamento> getParticipantes() {
		return participantes;
	}

}// class CancelamentoBean.