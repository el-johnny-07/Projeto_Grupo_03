package br.ufscar.streaming.controller;

import br.ufscar.streaming.domain.MediaCategory;
import br.ufscar.streaming.service.spec.ITrackService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** Busca no catálogo por termo livre, categoria e tag (RF016/UC05). A consulta roda no banco. */
@Controller
public class BuscaController {

    @Autowired
    private ITrackService trackService;

    @GetMapping("/busca")
    public String buscar(@RequestParam(required = false) String q,
                         @RequestParam(required = false) MediaCategory categoria,
                         @RequestParam(required = false) String tag,
                         ModelMap model) {
        long inicio = System.nanoTime();
        model.addAttribute("resultados", trackService.buscar(q, categoria, tag));
        model.addAttribute("tempoMs", Math.round((System.nanoTime() - inicio) / 10_000.0) / 100.0);
        model.addAttribute("q", q == null ? "" : q);
        model.addAttribute("tag", tag == null ? "" : tag);
        model.addAttribute("categoria", categoria);
        return "busca";
    }
}
