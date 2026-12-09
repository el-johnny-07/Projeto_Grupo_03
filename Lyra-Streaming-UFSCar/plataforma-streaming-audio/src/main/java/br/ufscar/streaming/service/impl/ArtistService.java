package br.ufscar.streaming.service.impl;

import br.ufscar.streaming.dao.IAlbumDAO;
import br.ufscar.streaming.dao.IArtistProfileDAO;
import br.ufscar.streaming.dao.IAudioTrackDAO;
import br.ufscar.streaming.dao.IUserDAO;
import br.ufscar.streaming.domain.*;
import br.ufscar.streaming.dto.ArtistForm;
import br.ufscar.streaming.exception.BusinessException;
import br.ufscar.streaming.exception.ResourceNotFoundException;
import br.ufscar.streaming.service.spec.IArtistService;
import br.ufscar.streaming.service.spec.IAuditService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

@Service
@Transactional(readOnly = false)
public class ArtistService implements IArtistService {

    private static final String[] GRADIENTS = {"grad-emerald", "grad-indigo", "grad-amber", "grad-rose", "grad-cyan", "grad-violet"};

    @Autowired private IArtistProfileDAO artistDAO;
    @Autowired private IAlbumDAO albumDAO;
    @Autowired private IAudioTrackDAO trackDAO;
    @Autowired private IUserDAO userDAO;
    @Autowired private IAuditService auditService;

    @Override
    @Transactional(readOnly = true)
    public List<ArtistProfile> listar() {
        return artistDAO.findAllByOrderByArtisticNameAsc();
    }

    @Override
    @Transactional(readOnly = true)
    public ArtistProfile buscarPorId(Long id) {
        return artistDAO.findById(id).orElseThrow(() -> new ResourceNotFoundException("Artista " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ArtistProfile> listarDoUsuario(Long ownerUserId) {
        return artistDAO.findAllByOrderByArtisticNameAsc().stream()
                .filter(a -> ownerUserId.equals(a.getOwnerUserId()))
                .toList();
    }

    @Override
    public ArtistProfile criar(Long ownerId, ArtistForm form) {
        User owner = userDAO.findById(ownerId).orElseThrow(() -> new ResourceNotFoundException("Usuário " + ownerId));
        if (owner.getRole() != Role.CRIADOR && owner.getRole() != Role.ADMINISTRADOR) {
            throw new AccessDeniedException("Apenas criadores criam perfis de artista");
        }
        String gradient = GRADIENTS[(int) (artistDAO.count() % GRADIENTS.length)];
        ArtistProfile artist = artistDAO.save(new ArtistProfile(form.getArtisticName().trim(),
                form.getBiography() == null ? "" : form.getBiography().trim(), gradient,
                form.getGenres().trim(), owner.getId(), 0));
        auditService.registrar(owner.getFullName(), owner.getRole().name(), "NOVO_ARTISTA", artist.getArtisticName(),
                "Perfil de artista criado.");
        return artist;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Album> listarAlbuns(Long artistId) {
        return albumDAO.findByArtistId(artistId);
    }

    @Override
    public Album criarAlbum(Long actorId, Long artistId, String title, String modality, Collection<Long> trackIds) {
        if (title == null || title.isBlank() || title.length() > 255) {
            throw new BusinessException("erro.album.titulo");
        }
        ReleaseModality parsed;
        try {
            parsed = ReleaseModality.valueOf(modality);
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new BusinessException("erro.album.modalidade", e);
        }
        ArtistProfile artist = buscarPorId(artistId);
        User actor = userDAO.findById(actorId).orElseThrow(() -> new ResourceNotFoundException("Usuário " + actorId));
        if (!actorId.equals(artist.getOwnerUserId()) && actor.getRole() != Role.ADMINISTRADOR) {
            throw new AccessDeniedException("Artista pertence a outro usuário");
        }
        LocalDate today = LocalDate.now();
        Album album = albumDAO.save(new Album(title.trim(), parsed, artist.getId(), artist.getArtisticName(),
                today.getYear(), today.toString(), "", artist.getPhotoUrl(), artist.getArtisticName()));
        int order = 1;
        if (trackIds != null) {
            for (Long trackId : trackIds) {
                AudioTrack track = trackDAO.findById(trackId).orElse(null);
                if (track != null && artist.getId().equals(track.getArtistId()) && track.getStatus() == MediaStatus.ATIVO) {
                    track.setAlbumId(album.getId());
                    track.setAlbumTitle(album.getTitle());
                    track.setTrackOrder(order++);
                }
            }
        }
        auditService.registrar(actor.getFullName(), actor.getRole().name(), "NOVO_ALBUM", album.getTitle(),
                "Álbum criado com " + (order - 1) + " faixa(s).");
        return album;
    }
}
