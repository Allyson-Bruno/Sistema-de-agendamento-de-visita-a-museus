package museu.api;

import java.util.Map;

import javax.enterprise.inject.spi.CDI;
import javax.ws.rs.Consumes;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

import museu.servico.GraphQLServico;

@Path("/graphql")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class GraphQLResource {

	public record Requisicao(String query) {
	}

	@POST
	public Response consultar(Requisicao requisicao) {
		if (requisicao == null || requisicao.query() == null || requisicao.query().isBlank()) {
			return Response.status(Response.Status.BAD_REQUEST)
					.entity(Map.of("mensagem", "Informe a consulta no campo query.")).build();
		}

		GraphQLServico servico = CDI.current().select(GraphQLServico.class).get();

		return Response.ok(servico.executar(requisicao.query())).build();
	}
	
	@GET
	public Response consultarPelaUrl(@QueryParam("query") String query) {
	    return consultar(new Requisicao(query));
	}
	
}//class GraphQLResource.