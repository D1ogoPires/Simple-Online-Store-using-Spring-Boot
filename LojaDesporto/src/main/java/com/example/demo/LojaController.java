package com.example.demo;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

@Controller
@SessionAttributes("carrinho")
public class LojaController {

    @Autowired
    private ProdutoRepository produtoRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;
    
    @Autowired
    private VendaRepository vendaRepository;
    
    @Autowired
    private ClienteRepository clienteRepository;

    @Autowired
    private CarrinhoService carrinhoService;

    @Autowired
    private VendaService vendaService;
    
    @Autowired
    private PasswordEncoder passwordEncoder;

    @ModelAttribute("carrinho")
    public List<ItemCarrinho> inicializarCarrinho() {
        return new java.util.ArrayList<>();
    }

    @GetMapping("/loja/all_products")
    public String verProdutos(
            @RequestParam(name = "categoriaId", required = false) Integer categoriaId,
            Model model) {

        model.addAttribute("categorias", categoriaRepository.findAll());

        List<Produto> produtos;
        if (categoriaId != null) {
            Categoria categoria = categoriaRepository.findById(categoriaId)
                    .orElse(null);
            produtos = produtoRepository.findByCategoria(categoria);
            model.addAttribute("categoriaSelecionada", categoria);
        } else {
            produtos = (List<Produto>) produtoRepository.findAll();
        }

        model.addAttribute("produtos", produtos);
        return "all_products";
    }

    @PostMapping("/loja/add_carrinho")
    public String adicionarAoCarrinho(
            @RequestParam("produtoId") Integer produtoId,
            @RequestParam("quantidade") int quantidade,
            @ModelAttribute("carrinho") List<ItemCarrinho> carrinho,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
    	
    	Produto prod = carrinhoService.getProdutoById(produtoId);
    	
    	
    	int stockDisponivel = prod.getStockDisponivel();
    	if (quantidade > stockDisponivel) {
    		redirectAttributes.addFlashAttribute("erro", "Stock insuficiente para o produto '" + prod.getNome() + "'. Disponível: " + stockDisponivel);
			return "redirect:/loja/all_products";
		}
    	
    	
        boolean existe = false;
        for (ItemCarrinho item : carrinho) {
            if (item.getId().equals(produtoId)) {
                item.setQuantidade(item.getQuantidade() + quantidade);
                existe = true;
                break;
            }
        }

        if (!existe) {
            carrinho.add(new ItemCarrinho(produtoId, quantidade));
        }

        prod = carrinhoService.getProdutoById(produtoId);
        if (prod != null) {
            carrinhoService.reservarProduto(prod, quantidade);
        }

        session.setAttribute("carrinho", carrinho);
        return "redirect:/loja/all_products";
    }

    @GetMapping("/loja/carrinho")
    public String mostrarCarrinho(
            @ModelAttribute("carrinho") List<ItemCarrinho> carrinho,
            Model model) {

        List<java.util.Map<String, Object>> detalhesCarrinho = new java.util.ArrayList<>();
        double totalGeral = 0;

        for (ItemCarrinho item : carrinho) {
            Produto p = produtoRepository.findById(item.getId()).orElse(null);
            if (p != null) {
                java.util.Map<String, Object> info = new java.util.HashMap<>();
                info.put("produto", p);
                info.put("quantidade", item.getQuantidade());
                info.put("subtotal", p.getPreco() * item.getQuantidade());
                totalGeral += p.getPreco() * item.getQuantidade();
                detalhesCarrinho.add(info);
            }
        }

        model.addAttribute("detalhesCarrinho", detalhesCarrinho);
        model.addAttribute("total", totalGeral);

        return "carrinho";
    }

    @PostMapping("/loja/alterar_carrinho")
    public String alterarQuantidadeCarrinho(
            @RequestParam("produtoId") Integer produtoId,
            @RequestParam("novaQuantidade") int novaQuantidade,
            @ModelAttribute("carrinho") List<ItemCarrinho> carrinho,
            HttpSession session,
            Model model) {

        for (ItemCarrinho item : carrinho) {
            if (item.getId().equals(produtoId)) {
                int antigo = item.getQuantidade();
                int delta = novaQuantidade - antigo;

                Produto p = carrinhoService.getProdutoById(produtoId);
                if (p == null) {
                    model.addAttribute("erro", "Produto não encontrado (ID: " + produtoId + ")");
                    return "erro";
                }

                if (delta > 0) {
                    int disponivel = carrinhoService.getStockDisponivel(p);
                    if (disponivel < delta) {
                        model.addAttribute("erro", "Stock insuficiente (disponível: "
                                + disponivel + ") para o produto '" + p.getNome() + "'");
                        return "erro";
                    }
                    carrinhoService.reservarProduto(p, delta);
                } else if (delta < 0) {
                    carrinhoService.liberarProduto(p, -delta);
                }
                item.setQuantidade(novaQuantidade);
                break;
            }
        }

        session.setAttribute("carrinho", carrinho);
        return "redirect:/loja/carrinho";
    }

    @PostMapping("/loja/remover_carrinho")
    public String removerDoCarrinho(
            @RequestParam("produtoId") Integer produtoId,
            @ModelAttribute("carrinho") List<ItemCarrinho> carrinho,
            HttpSession session) {

        java.util.Iterator<ItemCarrinho> it = carrinho.iterator();
        while (it.hasNext()) {
            ItemCarrinho item = it.next();
            if (item.getId().equals(produtoId)) {
                Produto p = carrinhoService.getProdutoById(produtoId);
                if (p != null) {
                    carrinhoService.liberarProduto(p, item.getQuantidade());
                }
                it.remove();
                break;
            }
        }

        session.setAttribute("carrinho", carrinho);
        return "redirect:/loja/carrinho";
    }

    @PostMapping("/loja/checkout")
    public String checkout(
            @ModelAttribute("carrinho") List<ItemCarrinho> carrinho,
            HttpSession session,
            Model model) {

        Integer idCliente = (Integer) session.getAttribute("clienteId");
        if (idCliente == null) {
            model.addAttribute("erro", "Cliente não está autenticado.");
            return "erro";
        }

        try {
            Venda venda = vendaService.finalizarCompra(carrinho, idCliente);

            carrinho.clear();
            session.setAttribute("carrinho", carrinho);

            return "redirect:/loja/fatura/" + venda.getId();
        } catch (RuntimeException e) {
            model.addAttribute("erro", e.getMessage());
            return "erro";
        }
    }

    @GetMapping("/loja/fatura/{vendaId}")
    public String mostrarFatura(
            @PathVariable("vendaId") Integer vendaId,
            Model model) {

        Venda venda = vendaService.buscarPorId(vendaId);
        if (venda == null) {
            model.addAttribute("erro", "Venda não encontrada (ID: " + vendaId + ")");
            return "erro";
        }

        model.addAttribute("venda", venda);
        return "invoice";
    }

    @GetMapping("/loja/fatura/{vendaId}/pdf")
    public void gerarPdfFatura(
            @PathVariable("vendaId") Integer vendaId,
            HttpServletResponse response) throws IOException {

        Venda venda = vendaService.buscarPorId(vendaId);
        if (venda == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "Venda não encontrada");
            return;
        }

        response.setContentType("application/pdf");
        String filename = "fatura-" + vendaId + ".pdf";
        response.setHeader("Content-Disposition", "attachment; filename=\"" + filename + "\"");

        try {
            PdfGenerator.gerarFaturaPdf(venda, response.getOutputStream());
        } catch (Exception e) {
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Erro ao gerar PDF");
        }
    }
    
    @GetMapping("/loja/historico")
    public String historicoCompras(HttpSession session, Model model) {
        Integer clienteId = (Integer) session.getAttribute("clienteId");
        if (clienteId == null) {
            return "redirect:/login";
        }

        List<Venda> vendas = vendaRepository.findByClienteIdOrderByDataDesc(clienteId);

        double totalGasto = vendas.stream()
                                  .mapToDouble(Venda::getTotal)
                                  .sum();

        model.addAttribute("vendas", vendas);
        model.addAttribute("totalGasto", totalGasto);
        return "historico";
    }
    
    @GetMapping("/loja/estatisticas")
    public String estatisticasCliente(HttpSession session, Model model) {
        Integer clienteId = (Integer) session.getAttribute("clienteId");
        if (clienteId == null) {
            return "redirect:/login";
        }

        List<Venda> todasVendas = vendaRepository.findByClienteIdOrderByDataDesc(clienteId);

        LocalDateTime agora = LocalDateTime.now();

        double gastoUltimoDia = 0.0;
        double gastoUltimaSemana = 0.0;
        double gastoUltimoMes = 0.0;
        int totalCompras = todasVendas.size();

        Map<String, Integer> quantidadePorProduto = new HashMap<>();

        for (Venda venda : todasVendas) {
            LocalDateTime dataVenda = venda.getData();

            double totalVenda = venda.getTotal();

            if (ChronoUnit.HOURS.between(dataVenda, agora) <= 24) {
                gastoUltimoDia += totalVenda;
            }
            if (ChronoUnit.DAYS.between(dataVenda, agora) <= 7) {
                gastoUltimaSemana += totalVenda;
            }
            if (ChronoUnit.DAYS.between(dataVenda, agora) <= 30) {
                gastoUltimoMes += totalVenda;
            }

            venda.getItens().forEach(itemVendido -> {
                String nomeProd = itemVendido.getProduto().getNome();
                int qtd = itemVendido.getQuantidade();
                quantidadePorProduto.merge(nomeProd, qtd, Integer::sum);
            });
        }

        String produtoMaisComprado = "—";
        int maiorQuantidade = 0;
        for (Map.Entry<String, Integer> entry : quantidadePorProduto.entrySet()) {
            if (entry.getValue() > maiorQuantidade) {
                maiorQuantidade = entry.getValue();
                produtoMaisComprado = entry.getKey();
            }
        }

        model.addAttribute("gastoUltimoDia", gastoUltimoDia);
        model.addAttribute("gastoUltimaSemana", gastoUltimaSemana);
        model.addAttribute("gastoUltimoMes", gastoUltimoMes);
        model.addAttribute("totalCompras", totalCompras);
        model.addAttribute("produtoMaisComprado", produtoMaisComprado);
        model.addAttribute("quantidadeMaisComprada", maiorQuantidade);

        return "estatisticas";
    }
    
    @GetMapping("/loja/perfil")
    public String mostrarPerfil(HttpSession session, Model model) {
        Integer clienteId = (Integer) session.getAttribute("clienteId");
        if (clienteId == null) {
            return "redirect:/login";
        }

        Optional<Cliente> opt = clienteRepository.findById(clienteId);
        if (opt.isEmpty()) {
            session.removeAttribute("clienteId");
            return "redirect:/login";
        }

        model.addAttribute("cliente", opt.get());
        return "perfil";
    }
    
    @PostMapping("/loja/perfil")
    public String salvarPerfil(
            @ModelAttribute("cliente") Cliente formCliente,
            Model model,
            HttpSession session
    ) {
        Integer clienteId = (Integer) session.getAttribute("clienteId");
        if (clienteId == null) {
            return "redirect:/login";
        }

        Optional<Cliente> opt = clienteRepository.findById(clienteId);
        if (opt.isEmpty()) {
            session.removeAttribute("clienteId");
            return "redirect:/login";
        }

        Cliente clienteNoBanco = opt.get();
        clienteNoBanco.setNome(formCliente.getNome());
        clienteNoBanco.setEmail(formCliente.getEmail());
        clienteRepository.save(clienteNoBanco);

        model.addAttribute("cliente", clienteNoBanco);
        model.addAttribute("successMsg", "Perfil atualizado com sucesso!");
        return "perfil";
    }
    
    @GetMapping("/loja/alterarSenha")
    public String mostrarFormAlterarSenha(HttpSession session, Model model) {
        Integer clienteId = (Integer) session.getAttribute("clienteId");
        if (clienteId == null) {
            return "redirect:/login";
        }

        return "alterarSenha";
    }
 
    @PostMapping("/loja/alterarSenha")
    public String processarAlterarSenha(
            @RequestParam("senhaAtual") String senhaAtual,
            @RequestParam("novaSenha") String novaSenha,
            @RequestParam("confirmaSenha") String confirmaSenha,
            Model model,
            HttpSession session
    ) {
        Integer clienteId = (Integer) session.getAttribute("clienteId");
        if (clienteId == null) {
            return "redirect:/login";
        }

        Optional<Cliente> opt = clienteRepository.findById(clienteId);
        if (opt.isEmpty()) {
            session.removeAttribute("clienteId");
            return "redirect:/login";
        }

        Cliente cliente = opt.get();

        if (!cliente.getPassword().equals(senhaAtual) && !passwordEncoder.matches(senhaAtual, cliente.getPassword())) {
            model.addAttribute("errorMsg", "Senha atual incorreta.");
            return "alterarSenha";
        }

        if (!novaSenha.equals(confirmaSenha)) {
            model.addAttribute("errorMsg", "Nova senha e confirmação não coincidem.");
            return "alterarSenha";
        }

        cliente.setPassword(passwordEncoder.encode(novaSenha));
        clienteRepository.save(cliente);

        model.addAttribute("successMsg", "Senha alterada com sucesso!");
        return "alterarSenha";
    }
   
    @GetMapping("/loja")
    public String showLojaPage() {
        return "loja";
    }
}
