package br.ufscar.streaming.dao;

import br.ufscar.streaming.domain.AudioTrack;
import br.ufscar.streaming.domain.MediaStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Collection;
import java.util.List;

/**
 * DAO da entidade {@link AudioTrack}. Estende {@link JpaSpecificationExecutor} para que a busca
 * (RF016) seja executada no banco de dados, e não em memória.
 */
public interface IAudioTrackDAO extends JpaRepository<AudioTrack, Long>, JpaSpecificationExecutor<AudioTrack> {

    List<AudioTrack> findByStatusOrderByPlaysLast24hDesc(MediaStatus status);

    List<AudioTrack> findTop12ByStatusOrderByPlaysLast24hDesc(MediaStatus status);

    List<AudioTrack> findTop12ByStatusOrderByPublishedAtDesc(MediaStatus status);

    List<AudioTrack> findByArtistIdAndStatusOrderByTrackOrderAsc(Long artistId, MediaStatus status);

    List<AudioTrack> findByAlbumIdAndStatusOrderByTrackOrderAsc(Long albumId, MediaStatus status);

    List<AudioTrack> findByArtistIdInAndStatusOrderByPublishedAtDesc(Collection<Long> artistIds, MediaStatus status);

    List<AudioTrack> findByCreatorUserIdAndStatusNotOrderByPublishedAtDesc(Long creatorUserId, MediaStatus status);

    List<AudioTrack> findByStatusNotOrderByPlaysTotalDesc(MediaStatus status);

    List<AudioTrack> findByCreatorUserIdAndStatusNotOrderByPlaysTotalDesc(Long creatorUserId, MediaStatus status);

    List<AudioTrack> findByIdInAndStatus(Collection<Long> ids, MediaStatus status);
}
