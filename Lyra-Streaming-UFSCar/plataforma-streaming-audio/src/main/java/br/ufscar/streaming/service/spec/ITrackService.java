package br.ufscar.streaming.service.spec;

import br.ufscar.streaming.domain.AudioTrack;
import br.ufscar.streaming.domain.MediaCategory;
import br.ufscar.streaming.domain.PlayHistory;
import br.ufscar.streaming.dto.StatsSummary;
import br.ufscar.streaming.dto.TrackUploadForm;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.util.Collection;
import java.util.List;

/** Catálogo de obras sonoras: consulta, busca, publicação, edição, remoção e telemetria. */
public interface ITrackService {

    AudioTrack buscarPorId(Long id);

    List<AudioTrack> listarRecentes();

    List<AudioTrack> listarMaisOuvidas();

    List<AudioTrack> listarDosArtistas(Collection<Long> artistIds);

    List<AudioTrack> listarPorArtista(Long artistId);

    List<AudioTrack> listarPorAlbum(Long albumId);

    List<AudioTrack> listarDoCriador(Long creatorUserId);

    List<AudioTrack> listarPorIds(Collection<Long> ids);

    /** Busca parametrizada executada no banco (RF016/RNF004). Qualquer filtro pode ser nulo ou vazio. */
    List<AudioTrack> buscar(String query, MediaCategory category, String tag);

    /** Valida os parâmetros técnicos de submissão (RF005/RF006). Lança BusinessException se inválidos. */
    void validarSubmissao(String format, int bitrateKbps, Integer coverWidth, Integer coverHeight);

    AudioTrack publicar(Long ownerId, TrackUploadForm form, MultipartFile audio, MultipartFile cover);

    void renomear(Long actorId, Long trackId, String title);

    /** Remoção lógica pelo autor (ou administrador) e encerramento de denúncias pendentes (RF008/UC04). */
    void remover(Long actorId, Long trackId);

    /** Faixa ativa que possui arquivo original armazenado. */
    AudioTrack buscarReproduzivelOriginal(Long trackId);

    Resource lerAudioOriginal(AudioTrack track);

    /**
     * Registra uma audição; só contabiliza estatística se ouvida por 30 s ou mais (RF015/RF022).
     *
     * @return {@code true} se a audição foi validada
     */
    boolean registrarReproducao(Long userId, Long trackId, int listenedSeconds);

    /** Últimas audições do usuário (RF015). */
    List<PlayHistory> listarHistorico(Long userId);

    /** Telemetria das faixas do criador (ou de todas, para administradores). */
    StatsSummary estatisticas(Long actorId, boolean last24h);
}
