package ti.resources;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.MatrixParam;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

@Path("/cotacao")
public class CotacaoResource {
	@GET
	@Path("/{valor}")
	@Produces(MediaType.TEXT_PLAIN)
	public String getCotacaoDollar(@PathParam("valor") String valor) {
		return "R$ "+Double.valueOf(valor) * 5.78;
	}
	
//	@GET
//	@Produces(MediaType.TEXT_PLAIN)
//	public String getCotacaoEuro(@MatrixParam("valor") String valor) {
//		return "R$ "+Double.valueOf(valor) * 6.36;
//	}
	
	@GET
	@Produces(MediaType.TEXT_PLAIN)
	public String getCotacaoLibra(@QueryParam("valor") String valor) {
		return "R$ "+Double.valueOf(valor) * 7.63;
	}
	
	@GET
	@Path("/dollartoreal")
	@Produces(MediaType.TEXT_PLAIN)
	public String getCotacaoDollarToReal() {
		return "R$ 5.78";
	}
	
	@GET
	@Path("eurotoreal")
	@Produces(MediaType.TEXT_PLAIN)
	public String getCotacaoEuroToReal() {
		return "R$ 6.36";
	}

}
