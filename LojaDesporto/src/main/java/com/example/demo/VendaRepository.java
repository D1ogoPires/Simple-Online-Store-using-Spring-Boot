package com.example.demo;

import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface VendaRepository extends CrudRepository<Venda, Integer> {

	List<Venda> findByClienteIdOrderByDataDesc(Integer clienteId);
    @Query("SELECT v FROM Venda v ORDER BY v.data DESC")
    
    List<Venda> findAllOrderByDataDesc();
}
