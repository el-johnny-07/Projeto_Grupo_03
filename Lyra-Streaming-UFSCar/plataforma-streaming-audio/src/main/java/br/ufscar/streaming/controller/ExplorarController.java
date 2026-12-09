package br.ufscar.streaming.controller;

import br.ufscar.streaming.domain.MediaCategory;
import br.ufscar.streaming.security.UserDetailsImpl;
import br.ufscar.streaming.service.spec.ITrackService;
import br.ufscar.streaming.service.spec.IUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** Página inicial: prateleiras de faixas lidas do banco (recentes, mais ouvidas, artistas seguidos). */
@Controller
public class ExplorarController {

    @Autowired
    private ITrackService trackService;

    @Autowired
    private IUserService userService;

    @GetMapping("/explorar")
    public String explorar(@RequestParam(required = false) MediaCategory categoria,
                           @AuthenticationPrincipal UserDetailsImpl principal, ModelMap model) {
        model.addAttribute("categoria", categoria);
        if (categoria != null) {
            model.addAttribute("resultados", trackService.buscar(null, categoria, null));
        } else {
            var followed = userService.buscarPorId(principal.getId()).getFollowedArtistIds();
            model.addAttribute("recentes", trackService.listarRecentes());
            model.addAttribute("maisOuvidas", trackService.listarMaisOuvidas());
            model.addAttribute("seguidos", trackService.listarDosArtistas(followed));
        }
        return "explorar";
    }
}
