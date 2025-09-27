package com.example.demo;

import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class CarrinhoService {

    @Autowired
    private ProdutoRepository produtoRepository;

    public Produto getProdutoById(Integer id) {
        Optional<Produto> opt = produtoRepository.findById(id);
        return opt.orElse(null);
    }

    public int getStockDisponivel(Produto produto) {
        if (produto == null) return 0;
        Integer stock = produto.getStock();
        Integer reservado = produto.getStockReservado();
        return (stock == null ? 0 : stock) - (reservado == null ? 0 : reservado);
    }

    public void reservarProduto(Produto produto, int quantidade) {
        int disponivel = getStockDisponivel(produto);
        if (disponivel < quantidade) {
            throw new RuntimeException("Stock insuficiente para reserva do produto \"" 
                                       + produto.getNome() + "\". Disponível: " 
                                       + disponivel + ", requisitado: " + quantidade);
        }
        Integer atualReservado = produto.getStockReservado();
        produto.setStockReservado((atualReservado == null ? 0 : atualReservado) + quantidade);
        produtoRepository.save(produto);
    }

    public void liberarProduto(Produto produto, int quantidade) {
        Integer atualReservado = produto.getStockReservado();
        int novoReservado = (atualReservado == null ? 0 : atualReservado) - quantidade;
        produto.setStockReservado(Math.max(0, novoReservado));
        produtoRepository.save(produto);
    }

}
