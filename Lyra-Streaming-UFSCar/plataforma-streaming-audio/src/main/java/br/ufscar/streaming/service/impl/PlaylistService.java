package br.ufscar.streaming.service.impl;

import br.ufscar.streaming.dao.IAudioTrackDAO;
import br.ufscar.streaming.dao.IPlaylistDAO;
import br.ufscar.streaming.dao.IUserDAO;
import br.ufscar.streaming.domain.MediaStatus;
import br.ufscar.streaming.domain.Playlist;
import br.ufscar.streaming.domain.User;
import br.ufscar.streaming.exception.BusinessException;
import br.ufscar.streaming.exception.ResourceNotFoundException;
import br.ufscar.streaming.service.spec.IPlaylistService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;

@Service
@Transactional(readOnly = false)
public class PlaylistService implements IPlaylistService {

    @Autowired private IPlaylistDAO playlistDAO;
    @Autowired private IUserDAO userDAO;
    @Autowired private IAudioTrackDAO trackDAO;

    @Override
    @Transactional(readOnly = true)
    public List<Playlist> listarVisiveis(Long userId) {
        return playlistDAO.findByOwnerUserIdOrPublicVisibleTrueOrderByNameAsc(userId);
    }

    @Override
    @Transactional(readOnly = true)
    public Playlist buscarVisivel(Long playlistId, Long userId) {
        Playlist playlist = playlistDAO.findById(playlistId)
                .orElseThrow(() -> new ResourceNotFoundException("Playlist " + playlistId));
        if (!playlist.isPublicVisible() && !userId.equals(playlist.getOwnerUserId())) {
            throw new ResourceNotFoundException("Playlist " + playlistId);
        }
        return playlist;
    }

    @Override
    public Playlist criar(Long userId, String name, String description) {
        if (name == null || name.isBlank() || name.length() > 255 || (description != null && description.length() > 500)) {
            throw new BusinessException("erro.playlist.invalida");
        }
        User owner = userDAO.findById(userId).orElseThrow(() -> new ResourceNotFoundException("Usuário " + userId));
        return playlistDAO.save(new Playlist(name.trim(), description == null ? "" : description.trim(), true,
                owner.getId(), owner.getFullName(), List.of()));
    }

    @Override
    public void adicionarFaixa(Long userId, Long playlistId, Long trackId) {
        Playlist playlist = loadOwned(userId, playlistId);
        trackDAO.findById(trackId).filter(t -> t.getStatus() == MediaStatus.ATIVO)
                .orElseThrow(() -> new ResourceNotFoundException("Faixa " + trackId));
        if (playlist.getTrackIds().contains(trackId)) {
            throw new BusinessException("erro.playlist.duplicada");
        }
        playlist.getTrackIds().add(trackId);
    }

    @Override
    public void moverFaixa(Long userId, Long playlistId, int index, int delta) {
        Playlist playlist = loadOwned(userId, playlistId);
        int target = index + delta;
        int size = playlist.getTrackIds().size();
        if (index >= 0 && index < size && target >= 0 && target < size) {
            Collections.swap(playlist.getTrackIds(), index, target);
        }
    }

    @Override
    public void removerFaixa(Long userId, Long playlistId, int index) {
        Playlist playlist = loadOwned(userId, playlistId);
        if (index >= 0 && index < playlist.getTrackIds().size()) {
            playlist.getTrackIds().remove(index);
        }
    }

    @Override
    public boolean alternarVisibilidade(Long userId, Long playlistId) {
        Playlist playlist = loadOwned(userId, playlistId);
        playlist.setPublicVisible(!playlist.isPublicVisible());
        return playlist.isPublicVisible();
    }

    private Playlist loadOwned(Long userId, Long playlistId) {
        Playlist playlist = playlistDAO.findById(playlistId)
                .orElseThrow(() -> new ResourceNotFoundException("Playlist " + playlistId));
        if (!userId.equals(playlist.getOwnerUserId())) {
            throw new AccessDeniedException("Playlist pertence a outro usuário");
        }
        return playlist;
    }
}
