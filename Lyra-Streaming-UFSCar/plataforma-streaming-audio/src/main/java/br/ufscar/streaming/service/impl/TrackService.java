package br.ufscar.streaming.service.impl;

import br.ufscar.streaming.dao.*;
import br.ufscar.streaming.domain.*;
import br.ufscar.streaming.dto.StatsSummary;
import br.ufscar.streaming.dto.TrackStat;
import br.ufscar.streaming.dto.TrackUploadForm;
import br.ufscar.streaming.exception.BusinessException;
import br.ufscar.streaming.exception.ResourceNotFoundException;
import br.ufscar.streaming.service.AudioStorage;
import br.ufscar.streaming.service.spec.IAuditService;
import br.ufscar.streaming.service.spec.IImageService;
import br.ufscar.streaming.service.spec.ITrackService;
import jakarta.persistence.criteria.Predicate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.*;

@Service
@Transactional(readOnly = false)
public class TrackService implements ITrackService {

    private static final List<String> FORMATS = List.of("WAV", "FLAC", "MP3");
    private static final int MIN_COVER_PX = 1400;
    private static final int MIN_MP3_KBPS = 320;
    private static final int VALID_PLAY_SECONDS = 30;

    @Autowired private IAudioTrackDAO trackDAO;
    @Autowired private IUserDAO userDAO;
    @Autowired private IArtistProfileDAO artistDAO;
    @Autowired private IPlayHistoryDAO historyDAO;
    @Autowired private IAbuseReportDAO reportDAO;
    @Autowired private IAuditService auditService;
    @Autowired private IImageService imageService;
    @Autowired private AudioStorage audioStorage;

    // ------------------------------------------------------------------ consultas

    @Override
    @Transactional(readOnly = true)
    public AudioTrack buscarPorId(Long id) {
        return trackDAO.findById(id).orElseThrow(() -> new ResourceNotFoundException("Faixa " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<AudioTrack> listarRecentes() {
        return trackDAO.findTop12ByStatusOrderByPublishedAtDesc(MediaStatus.ATIVO);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AudioTrack> listarMaisOuvidas() {
        return trackDAO.findTop12ByStatusOrderByPlaysLast24hDesc(MediaStatus.ATIVO);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AudioTrack> listarDosArtistas(Collection<Long> artistIds) {
        if (artistIds == null || artistIds.isEmpty()) {
            return List.of();
        }
        return trackDAO.findByArtistIdInAndStatusOrderByPublishedAtDesc(artistIds, MediaStatus.ATIVO);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AudioTrack> listarPorArtista(Long artistId) {
        return trackDAO.findByArtistIdAndStatusOrderByTrackOrderAsc(artistId, MediaStatus.ATIVO);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AudioTrack> listarPorAlbum(Long albumId) {
        return trackDAO.findByAlbumIdAndStatusOrderByTrackOrderAsc(albumId, MediaStatus.ATIVO);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AudioTrack> listarDoCriador(Long creatorUserId) {
        return trackDAO.findByCreatorUserIdAndStatusNotOrderByPublishedAtDesc(creatorUserId, MediaStatus.REMOVIDO);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AudioTrack> listarPorIds(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return trackDAO.findByIdInAndStatus(ids, MediaStatus.ATIVO);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AudioTrack> buscar(String query, MediaCategory category, String tag) {
        Specification<AudioTrack> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("status"), MediaStatus.ATIVO));
            if (category != null) {
                predicates.add(cb.equal(root.get("category"), category));
            }
            if (tag != null && !tag.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("tags")), like(tag), '\\'));
            }
            if (query != null && !query.isBlank()) {
                String pattern = like(query);
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), pattern, '\\'),
                        cb.like(cb.lower(root.get("authors")), pattern, '\\'),
                        cb.like(cb.lower(root.get("albumTitle")), pattern, '\\'),
                        cb.like(cb.lower(root.get("genre")), pattern, '\\'),
                        cb.like(cb.lower(root.get("tags")), pattern, '\\')));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return trackDAO.findAll(spec, Sort.by(Sort.Direction.DESC, "playsLast24h"));
    }

    private static String like(String term) {
        String escaped = term.trim().toLowerCase()
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + escaped + "%";
    }

    // ------------------------------------------------------------------ publicação

    @Override
    public void validarSubmissao(String format, int bitrateKbps, Integer coverWidth, Integer coverHeight) {
        String fmt = format == null ? "" : format.trim().toUpperCase();
        if (!FORMATS.contains(fmt)) {
            throw new BusinessException("erro.audio.formato");
        }
        if ("MP3".equals(fmt) && bitrateKbps < MIN_MP3_KBPS) {
            throw new BusinessException("erro.audio.bitrate");
        }
        if (coverWidth != null && coverHeight != null
                && (coverWidth < MIN_COVER_PX || coverHeight < MIN_COVER_PX)) {
            throw new BusinessException("erro.capa.resolucao");
        }
    }

    @Override
    public AudioTrack publicar(Long ownerId, TrackUploadForm form, MultipartFile audio, MultipartFile cover) {
        User owner = userDAO.findById(ownerId).orElseThrow(() -> new ResourceNotFoundException("Usuário " + ownerId));
        if (owner.isBlocked() || (owner.getRole() != Role.CRIADOR && owner.getRole() != Role.ADMINISTRADOR)) {
            throw new AccessDeniedException("Apenas criadores podem publicar");
        }
        if (audio == null || audio.isEmpty()) {
            throw new BusinessException("erro.audio.obrigatorio");
        }
        String format = form.getAudioFormat().trim().toUpperCase();
        CatalogImage coverImage = (cover == null || cover.isEmpty()) ? null : imageService.validar(cover);
        validarSubmissao(format, form.getBitrateKbps(),
                coverImage == null ? null : coverImage.getWidth(),
                coverImage == null ? null : coverImage.getHeight());

        Long artistId = null;
        if (form.getArtistId() != null) {
            ArtistProfile artist = artistDAO.findById(form.getArtistId())
                    .orElseThrow(() -> new ResourceNotFoundException("Artista " + form.getArtistId()));
            if (!owner.getId().equals(artist.getOwnerUserId()) && owner.getRole() != Role.ADMINISTRADOR) {
                throw new AccessDeniedException("Artista pertence a outro usuário");
            }
            artistId = artist.getId();
        }

        String key;
        try {
            key = audioStorage.save(audio, format);
        } catch (IllegalArgumentException e) {
            throw new BusinessException("erro.audio.conteudo", e);
        } catch (IOException e) {
            throw new BusinessException("erro.audio.gravacao", e);
        }
        discardAudioOnRollback(key);

        AudioTrack track = new AudioTrack(form.getTitle().trim(), form.getCategory(), form.getModality(),
                form.getAuthors().trim(), artistId, null, null,
                blankTo(form.getGenre(), "Independente"), form.getReleaseYear(),
                blankTo(form.getDescription(), ""), blankTo(form.getTags(), "independente"),
                format, form.getBitrateKbps(),
                coverImage == null ? 0 : coverImage.getWidth(), coverImage == null ? 0 : coverImage.getHeight(),
                coverImage == null ? "grad-emerald" : imageService.salvar(coverImage),
                form.getDurationSeconds(), 1, 0L, 0L, 0L, 0.0, owner.getId());
        track.setAudioFileKey(key);
        trackDAO.save(track);

        auditService.registrar(owner.getFullName(), owner.getRole().name(), "PUBLICACAO_AUDIO", track.getTitle(),
                "Formato " + format + " (" + track.getBitrateKbps() + " kbps) (UC01).");
        return track;
    }

    /** Se a transação sofrer rollback, o arquivo já gravado em disco é descartado. */
    private void discardAudioOnRollback(String key) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) {
                    audioStorage.discard(key, new IllegalStateException("rollback"));
                }
            }
        });
    }

    private static String blankTo(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    @Override
    public void renomear(Long actorId, Long trackId, String title) {
        if (title == null || title.isBlank() || title.length() > 255) {
            throw new BusinessException("erro.track.titulo");
        }
        AudioTrack track = loadOwned(actorId, trackId);
        track.setTitle(title.trim());
    }

    @Override
    public void remover(Long actorId, Long trackId) {
        AudioTrack track = loadOwned(actorId, trackId);
        track.setStatus(MediaStatus.REMOVIDO);
        for (AbuseReport report : reportDAO.findByTrackIdAndStatus(trackId, ReportStatus.PENDENTE)) {
            report.setStatus(ReportStatus.ENCERRADA_PERDA_OBJETO);
            report.setTechnicalOpinion("Encerrada automaticamente por perda de objeto: obra excluída pelo autor (UC04).");
            report.setResolvedAt(LocalDateTime.now());
        }
        User actor = userDAO.findById(actorId).orElseThrow();
        auditService.registrar(actor.getFullName(), actor.getRole().name(), "REMOCAO_AUDIO", track.getTitle(),
                "Obra removida do catálogo (RF008).");
    }

    private AudioTrack loadOwned(Long actorId, Long trackId) {
        AudioTrack track = buscarPorId(trackId);
        User actor = userDAO.findById(actorId).orElseThrow(() -> new ResourceNotFoundException("Usuário " + actorId));
        boolean owner = actorId.equals(track.getCreatorUserId());
        if ((!owner && actor.getRole() != Role.ADMINISTRADOR) || actor.isBlocked()) {
            throw new AccessDeniedException("Sem permissão sobre a faixa");
        }
        return track;
    }

    // ------------------------------------------------------------------ reprodução e telemetria

    @Override
    @Transactional(readOnly = true)
    public AudioTrack buscarReproduzivelOriginal(Long trackId) {
        return trackDAO.findById(trackId)
                .filter(t -> t.getAudioFileKey() != null && t.getStatus() == MediaStatus.ATIVO)
                .orElseThrow(() -> new ResourceNotFoundException("Faixa " + trackId));
    }

    @Override
    public Resource lerAudioOriginal(AudioTrack track) {
        Resource resource = audioStorage.read(track.getAudioFileKey());
        if (!resource.isReadable()) {
            throw new ResourceNotFoundException("Arquivo da faixa " + track.getId());
        }
        return resource;
    }

    @Override
    public boolean registrarReproducao(Long userId, Long trackId, int listenedSeconds) {
        AudioTrack track = trackDAO.findById(trackId)
                .filter(t -> t.getStatus() == MediaStatus.ATIVO)
                .orElseThrow(() -> new ResourceNotFoundException("Faixa " + trackId));
        boolean valid = listenedSeconds >= VALID_PLAY_SECONDS;
        if (valid) {
            boolean firstTime = !historyDAO.existsByUserIdAndTrackIdAndValidatedOver30sTrue(userId, trackId);
            track.setPlaysTotal(track.getPlaysTotal() + 1);
            track.setPlaysLast24h(track.getPlaysLast24h() + 1);
            if (firstTime) {
                track.setUniqueListeners(track.getUniqueListeners() + 1);
            }
        }
        historyDAO.save(new PlayHistory(userId, trackId, track.getTitle(), track.getAuthors(), listenedSeconds, valid));
        return valid;
    }

    @Override
    @Transactional(readOnly = true)
    public List<PlayHistory> listarHistorico(Long userId) {
        return historyDAO.findTop50ByUserIdOrderByPlayedAtDesc(userId);
    }

    @Override
    @Transactional(readOnly = true)
    public StatsSummary estatisticas(Long actorId, boolean last24h) {
        User actor = userDAO.findById(actorId).orElseThrow(() -> new ResourceNotFoundException("Usuário " + actorId));
        List<AudioTrack> tracks = actor.getRole() == Role.ADMINISTRADOR
                ? trackDAO.findByStatusNotOrderByPlaysTotalDesc(MediaStatus.REMOVIDO)
                : trackDAO.findByCreatorUserIdAndStatusNotOrderByPlaysTotalDesc(actorId, MediaStatus.REMOVIDO);
        List<TrackStat> rows = tracks.stream()
                .map(t -> new TrackStat(t.getTitle(), last24h ? t.getPlaysLast24h() : t.getPlaysTotal(),
                        t.getUniqueListeners(), t.getAvgRetentionPercent()))
                .toList();
        long plays = rows.stream().mapToLong(TrackStat::plays).sum();
        long unique = rows.stream().mapToLong(TrackStat::uniqueListeners).sum();
        double retention = rows.stream().mapToDouble(TrackStat::retentionPercent).average().orElse(0.0);
        long max = rows.stream().mapToLong(r -> Math.max(r.plays(), r.uniqueListeners())).max().orElse(0L);
        return new StatsSummary(plays, unique, Math.round(retention * 10.0) / 10.0, max, rows);
    }
}
