package com.example.demo;

import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.ui.Model;


@Controller
@RequestMapping("/admin/produtos")
public class ProdutoController {

    @Autowired
    private ProdutoRepository produtoRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @GetMapping("")
    public String showProdutosPage(Model model) {
        model.addAttribute("produto", new Produto());
        model.addAttribute("produtos", produtoRepository.findAll());
        model.addAttribute("categorias", categoriaRepository.findAll());
        return "produtos";
    }

    @GetMapping("/novo_produto")
    public String showNovoProdutoPage(Model model) {
        model.addAttribute("produto", new Produto());
        model.addAttribute("produtos", produtoRepository.findAll());
        model.addAttribute("categorias", categoriaRepository.findAll());
        return "novo_produto";
    }

    @PostMapping("/guardar")
    public String saveProduto(@ModelAttribute Produto novoProduto) {
        Optional<Produto> existente = produtoRepository.findByNomeAndPrecoAndCategoria(
                novoProduto.getNome(),
                novoProduto.getPreco(),
                novoProduto.getCategoria()
        );
        if (existente.isPresent()) {
            Produto p = existente.get();
            p.setStock(p.getStock() + novoProduto.getStock());
            produtoRepository.save(p);
        } else {
            produtoRepository.save(novoProduto);
        }
        return "redirect:/admin/produtos";
    }

    @GetMapping("/nova_categoria")
    public String showNovaCategoriaPage(Model model) {
        model.addAttribute("categoria", new Categoria());
        return "nova_categoria";
    }

    @PostMapping("/guardar_categoria")
    public String saveCategoria(@ModelAttribute Categoria categoria) {
        categoriaRepository.save(categoria);
        return "redirect:/admin/produtos/novo_produto";
    }

    @GetMapping("/editar/{id}")
    public String showEditarProdutoPage(@PathVariable("id") Integer id, Model model) {
        Optional<Produto> optional = produtoRepository.findById(id);
        if (optional.isEmpty()) {
            throw new RuntimeException("Produto não encontrado para o id :: " + id);
        }
        Produto p = optional.get();
        model.addAttribute("produto", p);
        model.addAttribute("categorias", categoriaRepository.findAll());
        return "editar_produto";
    }

    @PostMapping("/atualizar")
    public String atualizarProduto(@ModelAttribute("produto") Produto produtoAtualizado) {
        Optional<Produto> existente = produtoRepository.findById(produtoAtualizado.getProdutoId());
        if (existente.isPresent()) {
            Produto p = existente.get();
            p.setNome(produtoAtualizado.getNome());
            p.setPreco(produtoAtualizado.getPreco());
            p.setStock(produtoAtualizado.getStock());
            p.setCategoria(produtoAtualizado.getCategoria());
            produtoRepository.save(p);
        }
        return "redirect:/admin/produtos";
    }

    @GetMapping("/remover/{id}")
    public String removerProduto(@PathVariable Integer id,
                                 RedirectAttributes ra,
                                 Model model) {
        Optional<Produto> opt = produtoRepository.findById(id);
        if (opt.isEmpty()) {
            ra.addFlashAttribute("erro", "Produto não encontrado.");
            return "redirect:/admin/produtos";
        }

        Produto produto = opt.get();

        try {
            produtoRepository.delete(produto);
            ra.addFlashAttribute("sucesso", "Produto removido com sucesso.");
            return "redirect:/admin/produtos";
        }
        catch (DataIntegrityViolationException ex) {
            model.addAttribute("mensagemErro",
                "Não é possível remover o produto \"" + produto.getNome() +
                "\" porque ele já foi vendido (há registros de ItemVendido relacionados)."
            );
            return "produto-nao-removivel";
        }
    }
}

