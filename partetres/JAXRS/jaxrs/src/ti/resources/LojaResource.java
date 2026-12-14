package ti.resources;

import java.util.ArrayList;
import java.util.List;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import ti.modelo.Loja;
import ti.modelo.Produto;

@Path("/loja")
public class LojaResource {
	
	@GET
	@Path("/xml")
	@Produces(MediaType.APPLICATION_XML)
	public Loja getProdutoAsXML() {
		return getProdutosFake();
	}
	
	@GET
	@Path("/json")
	@Produces(MediaType.APPLICATION_JSON)
	public Loja getProdutoAsJSON() {
		return getProdutosFake();
	}
	
	public Loja getProdutosFake() {
		Produto p1 = new Produto();
		p1.setId(1L);
		p1.setNome("Arroz");
		p1.setDescricao("Arroz Integral");
		p1.setPreco(12.0);
		
		Produto p2 = new Produto();
		p2.setId(2L);
		p2.setNome("Feijão");
		p2.setDescricao("Feijão Carioca");
		p2.setPreco(15.0);
		
		List<Produto> produtos = new ArrayList();
		produtos.add(p1);
		produtos.add(p2);
		
		Loja loja = new Loja();
		loja.setProdutos(produtos);
		
		return loja;
	}

}
