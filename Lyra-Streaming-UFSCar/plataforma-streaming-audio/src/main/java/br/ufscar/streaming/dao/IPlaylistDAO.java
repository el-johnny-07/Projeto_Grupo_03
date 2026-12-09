package br.ufscar.streaming.dao;

import br.ufscar.streaming.domain.Playlist;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** DAO da entidade {@link Playlist}. */
public interface IPlaylistDAO extends JpaRepository<Playlist, Long> {

    /** Playlists que o usuário pode ver: as próprias e as públicas. */
    List<Playlist> findByOwnerUserIdOrPublicVisibleTrueOrderByNameAsc(Long ownerUserId);
}
