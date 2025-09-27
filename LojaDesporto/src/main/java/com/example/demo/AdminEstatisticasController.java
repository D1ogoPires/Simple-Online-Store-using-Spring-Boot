package com.example.demo;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.ui.Model;

@Controller
public class AdminEstatisticasController {
	
	@Autowired
	VendaRepository vendaRepository;
	
	@Autowired
	ProdutoRepository produtoRepository;

	
	@GetMapping("/admin/estatisticas")
	public String mostrarEstatisticas(Model model) {
		List<Venda> todasVendas = vendaRepository.findAllOrderByDataDesc();
		
		List<Produto> produtos = produtoRepository.findAll();
		ArrayList<Produto> produtosUnder = new ArrayList<Produto>();
		
		for (Produto produto : produtos) {
			if (produto.getStock() < 50) {
				produtosUnder.add(produto);
			}
		}
		
		Map<Produto, Integer> produtosVendidos = new HashMap<>();
		for (Venda venda : todasVendas) {
			for (ItemVendido item : venda.getItens()) {
				produtosVendidos.merge(item.getProduto(), item.getQuantidade(), Integer::sum);
			}
		}
		
		List<Map.Entry<Produto, Integer>> produtosMaisVendidos = produtosVendidos.entrySet().stream()
                .sorted(Map.Entry.<Produto, Integer>comparingByValue().reversed())
                .limit(1)
                .collect(Collectors.toList());
		
		List<Map.Entry<Produto, Integer>> produtosMenosVendidos = produtosVendidos.entrySet().stream()
                .sorted(Map.Entry.comparingByValue())
                .limit(1)
                .collect(Collectors.toList());
		
		
		Map<Cliente, Float> clientesTotais = new HashMap<>();
		for (Venda venda : todasVendas) {
			clientesTotais.merge(venda.getCliente(), venda.getTotal(), Float::sum);
		}
		
		
		
		List<Map.Entry<Cliente, Float>> melhoresClientes = clientesTotais.entrySet().stream()
				.sorted(Map.Entry.<Cliente, Float>comparingByValue().reversed())
				.limit(1)
				.collect(Collectors.toList());
		
		LocalDate hoje = LocalDate.now();
		LocalDateTime inicioDia = hoje.atStartOfDay();
		
		float totalDia = calcularFaturamentoPeriodo(todasVendas, inicioDia);
		
		LocalDateTime inicioSemana = hoje.minusDays(hoje.getDayOfWeek().getValue() - 1).atStartOfDay();
		
		float totalSemana = calcularFaturamentoPeriodo(todasVendas, inicioSemana);
		
		LocalDateTime inicioMes = YearMonth.now().atDay(1).atStartOfDay();
		
		float totalMes = calcularFaturamentoPeriodo(todasVendas, inicioMes);
		
		model.addAttribute("maisVendidos", produtosMaisVendidos);
        model.addAttribute("menosVendidos", produtosMenosVendidos);
        model.addAttribute("melhoresClientes", melhoresClientes);
        model.addAttribute("totalDia", totalDia);
        model.addAttribute("totalSemana", totalSemana);
        model.addAttribute("totalMes", totalMes);
        model.addAttribute("produtosUnder", produtosUnder);

        return "admin/estatisticas";
	}
	
	private float calcularFaturamentoPeriodo(List<Venda> vendas, LocalDateTime inicio) {
        return (float) vendas.stream()
                .filter(v -> v.getData().isAfter(inicio))
                .mapToDouble(Venda::getTotal)
                .sum();
    }
}
