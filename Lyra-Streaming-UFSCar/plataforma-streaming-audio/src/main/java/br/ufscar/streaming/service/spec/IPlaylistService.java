package br.ufscar.streaming.service.spec;

import br.ufscar.streaming.domain.Playlist;

import java.util.List;

/** Playlists do usuário (RF018–RF020). Somente o dono altera; playlists públicas são visíveis a todos. */
public interface IPlaylistService {

    List<Playlist> listarVisiveis(Long userId);

    Playlist buscarVisivel(Long playlistId, Long userId);

    Playlist criar(Long userId, String name, String description);

    void adicionarFaixa(Long userId, Long playlistId, Long trackId);

    void moverFaixa(Long userId, Long playlistId, int index, int delta);

    void removerFaixa(Long userId, Long playlistId, int index);

    boolean alternarVisibilidade(Long userId, Long playlistId);
}
