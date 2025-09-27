package com.example.demo;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AdminVendaController {

    @Autowired
    private VendaRepository vendaRepository;

    @GetMapping("/admin/vendas")
    public String listarVendas(Model model) {
        List<Venda> todasVendas = vendaRepository.findAllOrderByDataDesc();
        model.addAttribute("vendas", todasVendas);
        return "admin/vendas";
    }
}
