package br.ufscar.streaming.controller;

import br.ufscar.streaming.dto.ReportForm;
import br.ufscar.streaming.security.UserDetailsImpl;
import br.ufscar.streaming.service.spec.IReportService;
import br.ufscar.streaming.service.spec.ITrackService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Abertura de denúncias por qualquer usuário autenticado (UC04/RF024). */
@Controller
@RequestMapping("/denuncias")
public class DenunciaController {

    @Autowired private IReportService reportService;
    @Autowired private ITrackService trackService;

    @GetMapping("/nova")
    public String nova(@RequestParam("faixa") Long faixaId, ReportForm reportForm, ModelMap model) {
        reportForm.setTrackId(faixaId);
        model.addAttribute("faixa", trackService.buscarPorId(faixaId));
        return "denuncia";
    }

    @PostMapping
    public String criar(@Valid ReportForm reportForm, BindingResult result,
                        @AuthenticationPrincipal UserDetailsImpl principal, ModelMap model, RedirectAttributes attr) {
        if (result.hasErrors()) {
            model.addAttribute("faixa", trackService.buscarPorId(reportForm.getTrackId()));
            return "denuncia";
        }
        reportService.criar(principal.getId(), reportForm);
        attr.addFlashAttribute("success", "report.create.success");
        return "redirect:/explorar";
    }
}
