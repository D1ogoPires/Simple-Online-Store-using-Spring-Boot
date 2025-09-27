package com.example.demo;

import java.util.List;
import java.util.Optional;

import org.springframework.data.repository.CrudRepository;

public interface ProdutoRepository extends CrudRepository<Produto, Integer>{
	Optional<Produto> findByNomeAndPrecoAndCategoria(String nome, float preco, Categoria categoria);
	List<Produto> findByCategoria(Categoria categoria);
	List<Produto> findAll();
}
