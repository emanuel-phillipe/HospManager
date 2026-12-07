package com.praticamodular.HospManager.controller;

import java.util.Arrays;
import java.util.Objects;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.praticamodular.HospManager.exception.ConflitoException;
import com.praticamodular.HospManager.exception.RegraNegocioException;
import com.praticamodular.HospManager.model.enums.PerfilUsuario;
import com.praticamodular.HospManager.service.ContaUsuarioService;
import com.praticamodular.HospManager.service.UsuarioAutenticado;

@Controller
public class AutenticacaoController {
    private final ContaUsuarioService contas;

    public AutenticacaoController(ContaUsuarioService contas) {
        this.contas = contas;
    }

    @ModelAttribute("perfis")
    PerfilUsuario[] perfis() {
        return PerfilUsuario.values();
    }

    @GetMapping("/login")
    public String login(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        return usuario == null ? "login" : "redirect:/";
    }

    @GetMapping("/login/{perfil}")
    public String loginDoPerfil(@PathVariable String perfil, @AuthenticationPrincipal UsuarioAutenticado usuario,
            Model model) {
        model.addAttribute("perfil", localizarPerfil(perfil));
        return login(usuario);
    }

    @GetMapping("/cadastro")
    public String escolherCadastro(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        return usuario == null ? "cadastro-perfis" : "redirect:/";
    }

    @GetMapping("/cadastro/{perfil}")
    public String cadastro(@PathVariable String perfil, @AuthenticationPrincipal UsuarioAutenticado usuario,
            Model model) {
        if (usuario != null) return "redirect:/";
        model.addAttribute("dados", new Cadastro("", "", "", "", ""));
        model.addAttribute("perfil", localizarPerfil(perfil));
        return "cadastro";
    }

    @PostMapping("/cadastro/{perfil}")
    public String cadastrar(@PathVariable String perfil, @AuthenticationPrincipal UsuarioAutenticado usuario,
            @Valid @ModelAttribute("dados") Cadastro dados, BindingResult erros, Model model) {
        if (usuario != null) return "redirect:/";
        PerfilUsuario tipo = localizarPerfil(perfil);
        model.addAttribute("perfil", tipo);
        if (!Objects.equals(dados.senha(), dados.confirmacaoSenha())) {
            erros.rejectValue("confirmacaoSenha", "senha.divergente", "As senhas devem ser iguais.");
        }
        if (erros.hasErrors()) return "cadastro";

        try {
            contas.cadastrar(dados.email(), dados.nome(), dados.senha(), dados.convite(), tipo);
            return "redirect:/login/" + tipo.getRota() + "?cadastro";
        } catch (RegraNegocioException erro) {
            erros.reject("cadastro.invalido", erro.getMessage());
            return "cadastro";
        }
    }

    @GetMapping("/administracao/acessos")
    public String acessos(Model model) {
        model.addAttribute("dados", new Convite("", null));
        return "acessos";
    }

    @PostMapping("/administracao/acessos")
    public String convidar(@Valid @ModelAttribute("dados") Convite dados, BindingResult erros,
            RedirectAttributes retorno) {
        if (erros.hasErrors()) return "acessos";
        try {
            String codigo = contas.emitirConvite(dados.email(), dados.perfil());
            retorno.addFlashAttribute("codigo", codigo);
            retorno.addFlashAttribute("emailConvidado", dados.email());
            retorno.addFlashAttribute("perfilConvidado", dados.perfil());
            return "redirect:/administracao/acessos";
        } catch (ConflitoException erro) {
            erros.rejectValue("email", "email.cadastrado", erro.getMessage());
            return "acessos";
        }
    }

    private PerfilUsuario localizarPerfil(String rota) {
        return Arrays.stream(PerfilUsuario.values()).filter(perfil -> perfil.getRota().equals(rota))
                .findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    public record Cadastro(
            @NotBlank(message = "Informe seu nome.") @Size(max = 120, message = "Use até 120 caracteres.") String nome,
            @NotBlank(message = "Informe seu e-mail.") @Email(message = "Informe um e-mail válido.")
            @Size(max = 254, message = "Use até 254 caracteres.") String email,
            @NotBlank(message = "Informe a senha.") @Size(min = 12, max = 128, message = "Use de 12 a 128 caracteres.") String senha,
            @NotBlank(message = "Confirme sua senha.") String confirmacaoSenha,
            @NotBlank(message = "Informe o código do convite.") @Size(max = 128, message = "Código de convite inválido.") String convite) {}

    public record Convite(
            @NotBlank(message = "Informe o e-mail.") @Email(message = "Informe um e-mail válido.")
            @Size(max = 254, message = "Use até 254 caracteres.") String email,
            @NotNull(message = "Selecione um perfil.") PerfilUsuario perfil) {}
}
