package br.ufscar.streaming.controller;

import br.ufscar.streaming.dto.TrackUploadForm;
import br.ufscar.streaming.exception.BusinessException;
import br.ufscar.streaming.security.UserDetailsImpl;
import br.ufscar.streaming.service.spec.IArtistService;
import br.ufscar.streaming.service.spec.ITrackService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Estúdio do criador: publicação, renomeação e remoção de obras (UC01, RF005–RF008). Acesso: CRIADOR/ADMINISTRADOR. */
@Controller
@RequestMapping("/estudio")
public class EstudioController {

    @Autowired private ITrackService trackService;
    @Autowired private IArtistService artistService;

    @GetMapping
    public String estudio(TrackUploadForm trackUploadForm, @AuthenticationPrincipal UserDetailsImpl principal,
                          ModelMap model) {
        if (trackUploadForm.getAuthors() == null) {
            trackUploadForm.setAuthors(principal.getFullName());
        }
        return preencher(model, principal.getId());
    }

    @PostMapping("/publicar")
    public String publicar(@Valid TrackUploadForm trackUploadForm, BindingResult result,
                           @RequestParam(name = "audio", required = false) MultipartFile audio,
                           @RequestParam(name = "cover", required = false) MultipartFile cover,
                           @AuthenticationPrincipal UserDetailsImpl principal, ModelMap model,
                           RedirectAttributes attr) {
        if (!result.hasErrors()) {
            try {
                trackService.publicar(principal.getId(), trackUploadForm, audio, cover);
                attr.addFlashAttribute("success", "studio.publish.success");
                return "redirect:/estudio";
            } catch (BusinessException e) {
                model.addAttribute("fail", e.getMessage());
            }
        }
        return preencher(model, principal.getId());
    }

    @PostMapping("/{id}/renomear")
    public String renomear(@PathVariable Long id, @RequestParam String titulo,
                           @AuthenticationPrincipal UserDetailsImpl principal, RedirectAttributes attr) {
        trackService.renomear(principal.getId(), id, titulo);
        attr.addFlashAttribute("success", "studio.rename.success");
        return "redirect:/estudio";
    }

    @PostMapping("/{id}/remover")
    public String remover(@PathVariable Long id, @AuthenticationPrincipal UserDetailsImpl principal,
                          RedirectAttributes attr) {
        trackService.remover(principal.getId(), id);
        attr.addFlashAttribute("success", "studio.remove.success");
        return "redirect:/estudio";
    }

    private String preencher(ModelMap model, Long userId) {
        model.addAttribute("minhasFaixas", trackService.listarDoCriador(userId));
        model.addAttribute("meusArtistas", artistService.listarDoUsuario(userId));
        return "estudio";
    }
}
