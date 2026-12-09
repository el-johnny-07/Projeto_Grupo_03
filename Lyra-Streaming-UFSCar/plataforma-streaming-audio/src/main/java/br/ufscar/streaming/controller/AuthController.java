package br.ufscar.streaming.controller;

import br.ufscar.streaming.dto.RegisterForm;
import br.ufscar.streaming.exception.BusinessException;
import br.ufscar.streaming.service.spec.IUserService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Login (tratado pelo Spring Security) e auto-cadastro (RF001/UC06). */
@Controller
public class AuthController {

    @Autowired
    private IUserService userService;

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/cadastro")
    public String cadastro(RegisterForm registerForm) {
        return "registro";
    }

    @PostMapping("/cadastro")
    public String salvar(@Valid RegisterForm registerForm, BindingResult result, RedirectAttributes attr) {
        if (result.hasErrors()) {
            return "registro";
        }
        try {
            userService.cadastrar(registerForm.getFullName(), registerForm.getEmail(),
                    registerForm.getPassword(), registerForm.getRole());
        } catch (BusinessException e) {
            result.rejectValue("email", e.getMessage());
            return "registro";
        }
        attr.addFlashAttribute("success", "register.success");
        return "redirect:/login";
    }
}
