package museu.api;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.enterprise.inject.spi.CDI;
import javax.ws.rs.DELETE;
import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.WebApplicationException;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

import museu.dto.DetalhesAgendamento;
import museu.dto.PessoaAgendadaResposta;
import museu.servico.AgendamentoServico;

@Path("/agendamentos")
@Produces(MediaType.APPLICATION_JSON)
public class AgendamentoResource {

	@GET
	public Response listar(@QueryParam("museu") String museu, @QueryParam("data") String data) {

		if (museu == null || museu.isBlank() || data == null || data.isBlank()) {
			return erroDeConsulta("Informe o museu e a data da visita.");
		}

		long museuId;
		LocalDate dataVisita;

		try {
			museuId = Long.parseLong(museu);
			dataVisita = LocalDate.parse(data);
		} catch (NumberFormatException | DateTimeParseException e) {
			return erroDeConsulta("Use um ID numérico e uma data no formato YYYY-MM-DD.");
		}

		if (museuId <= 0) {
			return erroDeConsulta("O ID do museu deve ser maior que zero.");
		}

		AgendamentoServico servico = CDI.current().select(AgendamentoServico.class).get();

		return Response.ok(servico.listarPorMuseuEData(museuId, dataVisita)).build();
	}

	private Response erroDeConsulta(String mensagem) {
		return Response.status(Response.Status.BAD_REQUEST).entity(Map.of("mensagem", mensagem))
				.type(MediaType.APPLICATION_JSON).build();
	}

	@GET
	@Path("/{codigoConfirmacao}")
	public DetalhesAgendamento buscarPorCodigo(@PathParam("codigoConfirmacao") String codigoConfirmacao) {

		return consultarDetalhes(codigoConfirmacao);
	}

	@GET
	@Path("/{codigoConfirmacao}/pessoas")
	public List<PessoaAgendadaResposta> listarPessoas(@PathParam("codigoConfirmacao") String codigoConfirmacao) {

		return consultarDetalhes(codigoConfirmacao).pessoas();
	}

	private DetalhesAgendamento consultarDetalhes(String codigoConfirmacao) {
		UUID codigo = converterCodigo(codigoConfirmacao);

		AgendamentoServico servico = CDI.current().select(AgendamentoServico.class).get();

		return servico.buscarComprovante(codigo).map(DetalhesAgendamento::de)
				.orElseThrow(() -> new WebApplicationException(Response.status(Response.Status.NOT_FOUND)
						.entity(Map.of("mensagem", "Agendamento não encontrado.")).type(MediaType.APPLICATION_JSON)
						.build()));
	}

	@DELETE
	@Path("/{codigoConfirmacao}")
	public Response cancelarGrupo(@PathParam("codigoConfirmacao") String codigoConfirmacao) {

		UUID codigo = converterCodigo(codigoConfirmacao);
		AgendamentoServico servico = CDI.current().select(AgendamentoServico.class).get();

		try {
			servico.cancelarGrupo(codigo);
		} catch (IllegalArgumentException e) {
			if ("RESERVA_NAO_ENCONTRADA".equals(e.getMessage())) {
				return Response.status(Response.Status.NOT_FOUND)
						.entity(Map.of("mensagem", "Agendamento não encontrado.")).type(MediaType.APPLICATION_JSON)
						.build();
			}

			throw e;
		}

		return Response.ok(Map.of("mensagem", "Agendamento cancelado."), MediaType.APPLICATION_JSON).build();
	}

	private UUID converterCodigo(String codigoConfirmacao) {
		UUID codigo;

		try {
			codigo = UUID.fromString(codigoConfirmacao);
		} catch (IllegalArgumentException e) {
			throw new WebApplicationException(erroDeConsulta("Código de confirmação inválido."));
		}

		if (!codigo.toString().equalsIgnoreCase(codigoConfirmacao)) {
			throw new WebApplicationException(erroDeConsulta("Código de confirmação inválido."));
		}

		return codigo;
	}

}// class AgendamentoResource.