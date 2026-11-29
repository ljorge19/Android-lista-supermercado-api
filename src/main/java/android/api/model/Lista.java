package android.api.model;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonIgnore;
import org.springframework.data.annotation.Id;

public class Lista {
	
	@Id
    public String id;
	private String nome;
	private List<Produto> produtos;
	private String comentario;
	@JsonIgnore
	private String ownerId;
	public Lista() {
		super();
	}
	public Lista(String id, String nome, List<Produto> produtos, String comentario) {
		super();
		this.id = id;
		this.nome = nome;
		this.produtos = produtos;
		this.comentario = comentario;
	}
	public String getId() {
		return id;
	}
	public void setId(String id) {
		this.id = id;
	}
	@JsonIgnore
	public String getOwnerId() {
		return ownerId;
	}
	@JsonIgnore
	public void setOwnerId(String ownerId) {
		this.ownerId = ownerId;
	}
	public String getNome() {
		return nome;
	}
	public void setNome(String nome) {
		this.nome = nome;
	}
	@JsonProperty("produtos")
	public List<Produto> getprodutos() {
		return produtos;
	}
	@JsonProperty("produtos")
	public void setprodutos(List<Produto> produtos) {
		this.produtos = produtos;
	}
	@JsonProperty("comentario")
	public String getcomentario() {
		return comentario;
	}
	@JsonProperty("comentario")
	public void setcomentario(String comentario) {
		this.comentario = comentario;
	}
	@Override
	public String toString() {
		return "Receita [id=" + id + ", nome=" + nome + ", produtos=" + produtos + ", comentario=" + comentario + "]";
	}

}
