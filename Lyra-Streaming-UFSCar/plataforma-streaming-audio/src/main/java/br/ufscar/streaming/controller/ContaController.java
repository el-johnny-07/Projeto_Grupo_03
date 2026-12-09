package br.ufscar.streaming.controller;

import br.ufscar.streaming.security.UserDetailsImpl;
import br.ufscar.streaming.service.spec.IUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Conta do próprio usuário: perfil, foto e senha (RF003/RF004). */
@Controller
@RequestMapping("/conta")
public class ContaController {

    @Autowired
    private IUserService userService;

    @GetMapping
    public String conta() {
        return "conta";
    }

    @PostMapping("/perfil")
    public String perfil(@RequestParam String nome, @RequestParam(required = false) String bio,
                         @AuthenticationPrincipal UserDetailsImpl principal, RedirectAttributes attr) {
        userService.atualizarPerfil(principal.getId(), nome, bio);
        attr.addFlashAttribute("success", "account.profile.saved");
        return "redirect:/conta";
    }

    @PostMapping("/foto")
    public String foto(@RequestParam("foto") MultipartFile foto,
                       @AuthenticationPrincipal UserDetailsImpl principal, RedirectAttributes attr) {
        userService.atualizarFoto(principal.getId(), foto);
        attr.addFlashAttribute("success", "account.photo.saved");
        return "redirect:/conta";
    }

    @PostMapping("/senha")
    public String senha(@RequestParam String atual, @RequestParam String nova,
                        @AuthenticationPrincipal UserDetailsImpl principal, RedirectAttributes attr) {
        userService.alterarSenha(principal.getId(), atual, nova);
        attr.addFlashAttribute("success", "account.password.saved");
        return "redirect:/conta";
    }
}
