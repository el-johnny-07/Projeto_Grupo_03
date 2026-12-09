package br.ufscar.streaming.controller;

import br.ufscar.streaming.security.UserDetailsImpl;
import br.ufscar.streaming.service.spec.ITrackService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** Estatísticas do criador (RF022): execuções validadas (>30 s), ouvintes únicos e retenção. */
@Controller
public class TelemetriaController {

    @Autowired
    private ITrackService trackService;

    @GetMapping("/telemetria")
    public String telemetria(@RequestParam(defaultValue = "total") String periodo,
                             @AuthenticationPrincipal UserDetailsImpl principal, ModelMap model) {
        boolean ultimas24h = "24h".equals(periodo);
        model.addAttribute("periodo", ultimas24h ? "24h" : "total");
        model.addAttribute("stats", trackService.estatisticas(principal.getId(), ultimas24h));
        return "telemetria";
    }
}
