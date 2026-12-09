package br.ufscar.streaming.dao;

import br.ufscar.streaming.domain.Album;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** DAO da entidade {@link Album}. */
public interface IAlbumDAO extends JpaRepository<Album, Long> {

    List<Album> findByArtistId(Long artistId);
}
