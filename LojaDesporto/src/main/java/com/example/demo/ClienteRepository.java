package com.example.demo;

import org.springframework.data.repository.CrudRepository;

public interface ClienteRepository extends CrudRepository<Cliente, Integer>{
	Cliente findByEmail(String email);
	Cliente findByNomeIgnoreCase(String nome);
}
