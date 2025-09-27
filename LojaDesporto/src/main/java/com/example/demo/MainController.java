package com.example.demo;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

import jakarta.servlet.http.HttpSession;

import org.springframework.ui.Model;

@Controller
public class MainController {
	
	@Autowired
	private ClienteRepository clienteRepository;
	
	@Autowired
	private PasswordEncoder passwordEncoder;
	
	@GetMapping("/")
    public String redirectToLogin() {
        return "redirect:/login";
    }

    @GetMapping("/login")
    public String showLoginPage(Model model) {
    			model.addAttribute("cliente", new Cliente());
        return "login";
    }

    @PostMapping("/login")
    public String processLogin(
            @ModelAttribute("cliente") Cliente cliente, 
            Model model,
            HttpSession session) {

        Cliente user = clienteRepository.findByEmail(cliente.getEmail());
        if (user != null && (user.getPassword().equals(cliente.getPassword()) || passwordEncoder.matches(cliente.getPassword(), user.getPassword()))) {
            session.setAttribute("clienteId", user.getId());

            if (user.getNome().equalsIgnoreCase("admin")) {
                return "redirect:/admin";
            } else {
                return "redirect:/loja";
            }
        }

        model.addAttribute("error", "Email ou password inválidos.");
        return "login";
    }


    
    @GetMapping("/admin")
    public String showAdminPage() {
		return "admin";
	}
    	

    @GetMapping("/register")
    public String showRegisterPage(Model model) {
        model.addAttribute("cliente", new Cliente());
        return "register";
    }

    @PostMapping("/register")
    public String processRegister(@ModelAttribute("cliente") Cliente cliente, Model model) {
    	
    	if (cliente.getNome().equalsIgnoreCase("admin")) {
            Cliente adminExistente = clienteRepository.findByNomeIgnoreCase("admin");

            if (adminExistente != null) {
                model.addAttribute("error", "Nome não disponivel. Escolhe outro nome.");
                return "register";
            }
        }
    	
    	cliente.setPassword(passwordEncoder.encode(cliente.getPassword()));
        clienteRepository.save(cliente);
        model.addAttribute("success", "Conta criada com sucesso! Já podes iniciar sessão.");
        return "login";
    }
}
