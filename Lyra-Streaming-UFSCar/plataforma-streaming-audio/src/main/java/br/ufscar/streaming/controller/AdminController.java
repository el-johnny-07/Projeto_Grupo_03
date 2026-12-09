package br.ufscar.streaming.controller;

import br.ufscar.streaming.domain.Role;
import br.ufscar.streaming.security.UserDetailsImpl;
import br.ufscar.streaming.service.spec.IAuditService;
import br.ufscar.streaming.service.spec.IBackupService;
import br.ufscar.streaming.service.spec.IUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Map;

/** Administração: contas e papéis, auditoria e backup (UC09/RF026). Acesso: ADMINISTRADOR. */
@Controller
@RequestMapping("/admin")
public class AdminController {

    @Autowired private IUserService userService;
    @Autowired private IAuditService auditService;
    @Autowired private IBackupService backupService;

    @GetMapping
    public String painel(ModelMap model) {
        model.addAttribute("usuarios", userService.buscarTodos());
        model.addAttribute("logs", auditService.listarRecentes());
        model.addAttribute("papeis", Role.values());
        return "admin";
    }

    @PostMapping("/usuarios/{id}")
    public String atualizarConta(@PathVariable Long id, @RequestParam Role papel,
                                 @RequestParam(defaultValue = "false") boolean bloqueado,
                                 @AuthenticationPrincipal UserDetailsImpl principal, RedirectAttributes attr) {
        userService.administrarConta(principal.getId(), id, papel, bloqueado);
        attr.addFlashAttribute("success", "admin.user.updated");
        return "redirect:/admin";
    }

    @PostMapping("/backup")
    public String backup(@AuthenticationPrincipal UserDetailsImpl principal, RedirectAttributes attr) {
        Map<String, Object> resultado = backupService.executarBackup(principal.getFullName(), principal.getRole());
        if ("OK".equals(resultado.get("status"))) {
            attr.addFlashAttribute("success", "admin.backup.ok");
        } else {
            attr.addFlashAttribute("fail", "admin.backup.error");
        }
        return "redirect:/admin";
    }
}
