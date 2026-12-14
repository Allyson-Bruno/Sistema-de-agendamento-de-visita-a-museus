package ti.resources;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import ti.modelo.Produto;

@Path("/converte")
public class ConverteProdutoResource {
	@POST
	@Path("json/xml")
	@Consumes(MediaType.APPLICATION_JSON)
	@Produces(MediaType.APPLICATION_XML)
	public Produto converteToXML(Produto p) {
		return p;
	}
	
	@POST
	@Path("xml/json")
	@Consumes(MediaType.APPLICATION_XML)
	@Produces(MediaType.APPLICATION_JSON)
	public Produto converteToJson(Produto p) {
		return p;
	}
}
