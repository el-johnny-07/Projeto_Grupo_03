package br.ufscar.streaming.dao;

import br.ufscar.streaming.domain.ArtistProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** DAO da entidade {@link ArtistProfile}. */
public interface IArtistProfileDAO extends JpaRepository<ArtistProfile, Long> {

    List<ArtistProfile> findAllByOrderByArtisticNameAsc();
}
