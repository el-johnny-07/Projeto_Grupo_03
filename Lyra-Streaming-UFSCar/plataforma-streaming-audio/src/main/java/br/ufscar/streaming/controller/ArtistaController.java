package br.ufscar.streaming.controller;

import br.ufscar.streaming.domain.Album;
import br.ufscar.streaming.domain.ArtistProfile;
import br.ufscar.streaming.domain.AudioTrack;
import br.ufscar.streaming.domain.Role;
import br.ufscar.streaming.domain.User;
import br.ufscar.streaming.dto.ArtistForm;
import br.ufscar.streaming.security.UserDetailsImpl;
import br.ufscar.streaming.service.spec.IArtistService;
import br.ufscar.streaming.service.spec.ITrackService;
import br.ufscar.streaming.service.spec.IUserService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Artistas, álbuns e seguidores. Todo o conteúdo exibido vem do banco de dados. */
@Controller
@RequestMapping("/artistas")
public class ArtistaController {

    @Autowired private IArtistService artistService;
    @Autowired private ITrackService trackService;
    @Autowired private IUserService userService;

    @GetMapping
    public String listar(@RequestParam(required = false) Long id,
                         @AuthenticationPrincipal UserDetailsImpl principal, ModelMap model) {
        List<ArtistProfile> artistas = artistService.listar();
        model.addAttribute("artistas", artistas);
        if (artistas.isEmpty()) {
            return "artistas";
        }
        ArtistProfile artista = id != null ? artistService.buscarPorId(id) : artistas.get(0);
        User user = userService.buscarPorId(principal.getId());

        List<Album> albuns = artistService.listarAlbuns(artista.getId());
        Map<Long, List<AudioTrack>> faixasPorAlbum = new LinkedHashMap<>();
        for (Album album : albuns) {
            faixasPorAlbum.put(album.getId(), trackService.listarPorAlbum(album.getId()));
        }
        model.addAttribute("artista", artista);
        model.addAttribute("albuns", albuns);
        model.addAttribute("faixasPorAlbum", faixasPorAlbum);
        model.addAttribute("faixasDoArtista", trackService.listarPorArtista(artista.getId()));
        model.addAttribute("seguindo", user.getFollowedArtistIds().contains(artista.getId()));
        model.addAttribute("podeEditar",
                user.getId().equals(artista.getOwnerUserId()) || user.getRole() == Role.ADMINISTRADOR);
        return "artistas";
    }

    @GetMapping("/novo")
    public String novo(ArtistForm artistForm) {
        return "artista-form";
    }

    @PostMapping("/novo")
    public String salvar(@Valid ArtistForm artistForm, BindingResult result,
                         @AuthenticationPrincipal UserDetailsImpl principal, RedirectAttributes attr) {
        if (result.hasErrors()) {
            return "artista-form";
        }
        ArtistProfile artista = artistService.criar(principal.getId(), artistForm);
        attr.addFlashAttribute("success", "artist.create.success");
        return "redirect:/artistas?id=" + artista.getId();
    }

    @PostMapping("/{id}/seguir")
    public String seguir(@PathVariable Long id, @AuthenticationPrincipal UserDetailsImpl principal) {
        userService.alternarSeguirArtista(principal.getId(), id);
        return "redirect:/artistas?id=" + id;
    }

    @PostMapping("/{id}/albuns")
    public String criarAlbum(@PathVariable Long id, @RequestParam String titulo, @RequestParam String modalidade,
                             @RequestParam(required = false) List<Long> faixas,
                             @AuthenticationPrincipal UserDetailsImpl principal, RedirectAttributes attr) {
        artistService.criarAlbum(principal.getId(), id, titulo, modalidade, faixas);
        attr.addFlashAttribute("success", "album.create.success");
        return "redirect:/artistas?id=" + id;
    }
}
