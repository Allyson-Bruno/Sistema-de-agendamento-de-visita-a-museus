package museu.api;

import java.util.List;

import javax.enterprise.inject.spi.CDI;
import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;

import museu.dto.DadosMuseu;
import museu.servico.ConsultaMuseuServico;

@Path("/museus")
@Produces(MediaType.APPLICATION_JSON)
public class MuseuResource {

	@GET
	public List<DadosMuseu> listar() {
		ConsultaMuseuServico servico = CDI.current().select(ConsultaMuseuServico.class).get();

		return servico.listarMuseus();
	}
	
}//class MuseuResource.