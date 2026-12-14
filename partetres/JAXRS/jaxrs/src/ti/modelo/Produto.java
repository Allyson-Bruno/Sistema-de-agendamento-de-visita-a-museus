package ti.modelo;

import jakarta.xml.bind.annotation.XmlRootElement;

@XmlRootElement
public class Produto {
	private Long id;
	private String nome;
	private String descricao;
	private Double preco;
//	private Categoria categoria;
	
	public Long getId() {
		return id;
	}
	public void setId(Long id) {
		this.id = id;
	}
	public String getNome() {
		return nome;
	}
	public void setNome(String nome) {
		this.nome = nome;
	}
	public String getDescricao() {
		return descricao;
	}
	public void setDescricao(String descricao) {
		this.descricao = descricao;
	}
	public Double getPreco() {
		return preco;
	}
	public void setPreco(Double preco) {
		this.preco = preco;
	}
//	public Categoria getCategoria() {
//		return categoria;
//	}
//	public void setCategoria(Categoria categoria) {
//		this.categoria = categoria;
//	}
	@Override
	public String toString() {
		return String.format("Produto [id=%s, nome=%s, descricao=%s, preco=%s]", id, nome, descricao,
				preco);
	}
		
}
