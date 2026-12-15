package museu.api;

import java.util.List;

import javax.enterprise.inject.spi.CDI;
import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;

import museu.dto.DadosMuseu;
import museu.servico.ConsultaMuseuServico;

import java.util.Map;
import java.util.Optional;

import javax.ws.rs.PathParam;
import javax.ws.rs.core.Response;

@Path("/museus")
@Produces(MediaType.APPLICATION_JSON)
public class MuseuResource {

	@GET
	public List<DadosMuseu> listar() {
		ConsultaMuseuServico servico = CDI.current().select(ConsultaMuseuServico.class).get();

		return servico.listarMuseus();
	}
	
	
	@GET
	@Path("/{id}")
	public Response buscarPorId(@PathParam("id") Long id) {
	    ConsultaMuseuServico servico = CDI.current()
	            .select(ConsultaMuseuServico.class)
	            .get();

	    Optional<DadosMuseu> museu = servico.buscarPorId(id);

	    if (museu.isEmpty()) {
	        return Response.status(Response.Status.NOT_FOUND)
	                .entity(Map.of("mensagem", "Museu não encontrado."))
	                .build();
	    }

	    return Response.ok(museu.get()).build();
	}
}//class MuseuResource.