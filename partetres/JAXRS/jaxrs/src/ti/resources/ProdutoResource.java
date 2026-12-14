package ti.resources;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import ti.modelo.Produto;

@Path("/produtos")
public class ProdutoResource {
	
	@GET
	@Path("/xml/{id}")
	@Produces(MediaType.APPLICATION_XML)
	public Produto getProdutoAsXML(@PathParam("id") Long id) {
		return getProdutoFake(id);
	}
	
	@GET
	@Path("/json/{id}")
	@Produces(MediaType.APPLICATION_JSON)
	public Produto getProdutoAsJSON(@PathParam("id") Long id) {
		return getProdutoFake(id);
	}
	
	public Produto getProdutoFake(Long id) {
		Produto produto = new Produto();
		produto.setId(id);
		produto.setNome("Produto "+id);
		produto.setDescricao("Produto "+id);
		produto.setPreco(9.99*id);
		
		return produto;
	}

}
