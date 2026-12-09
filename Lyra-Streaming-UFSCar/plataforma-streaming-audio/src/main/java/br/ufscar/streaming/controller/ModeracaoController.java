package br.ufscar.streaming.controller;

import br.ufscar.streaming.security.UserDetailsImpl;
import br.ufscar.streaming.service.spec.IReportService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Fila de moderação (UC04/RF025). Acesso: MODERADOR e ADMINISTRADOR. */
@Controller
@RequestMapping("/moderacao")
public class ModeracaoController {

    @Autowired
    private IReportService reportService;

    @GetMapping
    public String fila(ModelMap model) {
        model.addAttribute("denuncias", reportService.listar());
        return "moderacao";
    }

    @PostMapping("/{id}/decidir")
    public String decidir(@PathVariable Long id, @RequestParam String decisao,
                          @RequestParam(required = false) String parecer,
                          @AuthenticationPrincipal UserDetailsImpl principal, RedirectAttributes attr) {
        reportService.decidir(principal.getId(), id, decisao, parecer);
        attr.addFlashAttribute("success", "moderation.decided");
        return "redirect:/moderacao";
    }
}
