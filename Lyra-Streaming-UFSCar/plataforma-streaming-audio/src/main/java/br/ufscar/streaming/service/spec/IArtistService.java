package br.ufscar.streaming.service.spec;

import br.ufscar.streaming.domain.Album;
import br.ufscar.streaming.domain.ArtistProfile;
import br.ufscar.streaming.dto.ArtistForm;

import java.util.Collection;
import java.util.List;

/** Perfis de artista e álbuns/EPs/singles. */
public interface IArtistService {

    List<ArtistProfile> listar();

    ArtistProfile buscarPorId(Long id);

    List<ArtistProfile> listarDoUsuario(Long ownerUserId);

    ArtistProfile criar(Long ownerId, ArtistForm form);

    List<Album> listarAlbuns(Long artistId);

    /** Cria um álbum vinculando faixas existentes do artista (ordem = ordem dos ids informados). */
    Album criarAlbum(Long actorId, Long artistId, String title, String modality, Collection<Long> trackIds);
}
