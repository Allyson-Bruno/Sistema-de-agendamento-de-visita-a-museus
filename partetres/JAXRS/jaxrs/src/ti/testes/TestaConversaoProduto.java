package ti.testes;

import jakarta.ws.rs.client.Client;
import jakarta.ws.rs.client.ClientBuilder;
import jakarta.ws.rs.client.Entity;
import jakarta.ws.rs.client.WebTarget;
import jakarta.ws.rs.core.Response;
import ti.modelo.Produto;

public class TestaConversaoProduto {
	public static void main(String[] args) {
		Client client = ClientBuilder.newClient();
		WebTarget target = client.target("http://localhost:8080/produtos/json/1");
		
		Response response = target.request().get();
		String json = response.readEntity(String.class);
		
		System.out.println(json);
		
		target = client.target("http://localhost:8080/converte/json/xml");
		response = target.request().post(Entity.json(json));
		
		String xml = response.readEntity(String.class);
		System.out.println(xml);
	}
}
