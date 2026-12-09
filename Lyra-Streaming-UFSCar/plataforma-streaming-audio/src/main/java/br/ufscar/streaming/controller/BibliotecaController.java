package br.ufscar.streaming.controller;

import br.ufscar.streaming.domain.AudioTrack;
import br.ufscar.streaming.domain.Playlist;
import br.ufscar.streaming.dto.PlaylistItem;
import br.ufscar.streaming.security.UserDetailsImpl;
import br.ufscar.streaming.service.spec.IPlaylistService;
import br.ufscar.streaming.service.spec.ITrackService;
import br.ufscar.streaming.service.spec.IUserService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Biblioteca do usuário: playlists, favoritos e histórico de reprodução (RF015, RF018–RF020). */
@Controller
@RequestMapping("/biblioteca")
public class BibliotecaController {

    @Autowired private IPlaylistService playlistService;
    @Autowired private ITrackService trackService;
    @Autowired private IUserService userService;

    @GetMapping
    public String biblioteca(@RequestParam(name = "playlist", required = false) Long playlistId,
                             @AuthenticationPrincipal UserDetailsImpl principal, ModelMap model) {
        Long userId = principal.getId();
        List<Playlist> playlists = playlistService.listarVisiveis(userId);
        model.addAttribute("playlists", playlists);

        if (!playlists.isEmpty()) {
            Playlist selecionada = playlistId != null
                    ? playlistService.buscarVisivel(playlistId, userId) : playlists.get(0);
            Map<Long, AudioTrack> porId = new HashMap<>();
            trackService.listarPorIds(selecionada.getTrackIds()).forEach(t -> porId.put(t.getId(), t));
            List<PlaylistItem> itens = new ArrayList<>();
            for (int i = 0; i < selecionada.getTrackIds().size(); i++) {
                AudioTrack track = porId.get(selecionada.getTrackIds().get(i));
                if (track != null) {
                    itens.add(new PlaylistItem(i, track));
                }
            }
            model.addAttribute("playlist", selecionada);
            model.addAttribute("itens", itens);
            model.addAttribute("souDono", userId.equals(selecionada.getOwnerUserId()));
        }
        model.addAttribute("favoritos", trackService.listarPorIds(userService.buscarPorId(userId).getFavoriteTrackIds()));
        model.addAttribute("historico", trackService.listarHistorico(userId));
        return "biblioteca";
    }

    @PostMapping("/playlists")
    public String criarPlaylist(@RequestParam String nome, @RequestParam(required = false) String descricao,
                                @AuthenticationPrincipal UserDetailsImpl principal, RedirectAttributes attr) {
        Playlist playlist = playlistService.criar(principal.getId(), nome, descricao);
        attr.addFlashAttribute("success", "playlist.create.success");
        return "redirect:/biblioteca?playlist=" + playlist.getId();
    }

    @PostMapping("/playlists/{id}/faixas")
    public String adicionarFaixa(@PathVariable Long id, @RequestParam Long faixa,
                                 @AuthenticationPrincipal UserDetailsImpl principal,
                                 HttpServletRequest request, RedirectAttributes attr) {
        playlistService.adicionarFaixa(principal.getId(), id, faixa);
        attr.addFlashAttribute("success", "playlist.track.added");
        return "redirect:" + GlobalControllerAdvice.originPath(request);
    }

    @PostMapping("/playlists/{id}/faixas/{index}/mover")
    public String mover(@PathVariable Long id, @PathVariable int index, @RequestParam int delta,
                        @AuthenticationPrincipal UserDetailsImpl principal) {
        playlistService.moverFaixa(principal.getId(), id, index, delta);
        return "redirect:/biblioteca?playlist=" + id;
    }

    @PostMapping("/playlists/{id}/faixas/{index}/remover")
    public String remover(@PathVariable Long id, @PathVariable int index,
                          @AuthenticationPrincipal UserDetailsImpl principal) {
        playlistService.removerFaixa(principal.getId(), id, index);
        return "redirect:/biblioteca?playlist=" + id;
    }

    @PostMapping("/playlists/{id}/visibilidade")
    public String visibilidade(@PathVariable Long id, @AuthenticationPrincipal UserDetailsImpl principal) {
        playlistService.alternarVisibilidade(principal.getId(), id);
        return "redirect:/biblioteca?playlist=" + id;
    }

    @PostMapping("/favoritos/{trackId}")
    public String favoritar(@PathVariable Long trackId, @AuthenticationPrincipal UserDetailsImpl principal,
                            HttpServletRequest request) {
        userService.alternarFavorito(principal.getId(), trackId);
        return "redirect:" + GlobalControllerAdvice.originPath(request);
    }
}
