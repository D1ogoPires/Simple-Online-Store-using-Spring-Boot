package com.example.demo;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import jakarta.transaction.Transactional;

@Service
public class VendaService {

    @Autowired
    private ProdutoRepository produtoRepository;

    @Autowired
    private ClienteRepository clienteRepository;

    @Autowired
    private VendaRepository vendaRepository;

    @Transactional
    public Venda finalizarCompra(List<ItemCarrinho> carrinho, Integer idCliente) {
        Optional<Cliente> optCliente = clienteRepository.findById(idCliente);
        if (!optCliente.isPresent()) {
            throw new RuntimeException("Cliente não encontrado para id: " + idCliente);
        }
        Cliente cliente = optCliente.get();

        for (ItemCarrinho item : carrinho) {
            Produto prod = produtoRepository.findById(item.getId())
                .orElseThrow(() -> new RuntimeException(
                    "Produto não encontrado (ID: " + item.getId() + ")"));

            int totalStock = prod.getStock();              
            int totalReservado = prod.getStockReservado();  
            int minhaReserva = item.getQuantidade();        

            int outrasReservas = totalReservado - minhaReserva;

            if (outrasReservas > totalStock) {
                throw new RuntimeException("Stock insuficiente para o produto '"
                    + prod.getNome() + "'. As reservas excedem o stock atual.");
            }
        }

        Venda venda = new Venda();
        venda.setCliente(cliente);
        venda.setData(LocalDateTime.now());
        venda.setTotal(0f);

        List<ItemVendido> itensVendidos = new ArrayList<>();
        float somaTotal = 0f;

        for (ItemCarrinho item : carrinho) {
            Produto prod = produtoRepository.findById(item.getId()).get();
            int quantidade = item.getQuantidade();

            int novoStock = prod.getStock() - quantidade;
            prod.setStock(novoStock);

            int novoReservado = prod.getStockReservado() - quantidade;
            prod.setStockReservado(novoReservado < 0 ? 0 : novoReservado);

            produtoRepository.save(prod);

            ItemVendido iv = new ItemVendido();
            iv.setProduto(prod);
            iv.setQuantidade(quantidade);
            iv.setPrecoUnitario(prod.getPreco());
            iv.setVenda(venda);
            itensVendidos.add(iv);

            somaTotal += quantidade * prod.getPreco();
        }

        venda.setItens(itensVendidos);
        venda.setTotal(somaTotal);

        Venda vendaSalva = vendaRepository.save(venda);
        return vendaSalva;
    }
    public Venda buscarPorId(Integer id) {
        return vendaRepository.findById(id).orElse(null);
    }
    
}
