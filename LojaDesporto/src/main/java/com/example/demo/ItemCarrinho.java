package com.example.demo;

public class ItemCarrinho {
	private Integer id;
	private Integer quantidade;
	
	public ItemCarrinho(Integer id, Integer quantidade) {
		this.id = id;
		this.quantidade = quantidade;
	}
	
	public Integer getId() {
		return id;
	}
	
	public void setId(Integer id) {
		this.id = id;
	}
	
	public Integer getQuantidade() {
		return quantidade;
	}
	
	public void setQuantidade(Integer quantidade) {
		this.quantidade = quantidade;
	}
}
