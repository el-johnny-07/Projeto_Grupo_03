package br.ufscar.streaming.controller;

import br.ufscar.streaming.domain.Playlist;
import br.ufscar.streaming.security.UserDetailsImpl;
import br.ufscar.streaming.service.spec.IPlaylistService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.List;

/** Fornece às páginas com cartões de faixa as playlists do usuário (menu "Adicionar à playlist"). */
@ControllerAdvice(assignableTypes = {ExplorarController.class, BuscaController.class, ArtistaController.class})
public class TrackCardAdvice {

    @Autowired
    private IPlaylistService playlistService;

    @ModelAttribute("minhasPlaylists")
    public List<Playlist> minhasPlaylists(@AuthenticationPrincipal UserDetailsImpl principal) {
        if (principal == null) {
            return List.of();
        }
        return playlistService.listarVisiveis(principal.getId()).stream()
                .filter(p -> principal.getId().equals(p.getOwnerUserId()))
                .toList();
    }
}
