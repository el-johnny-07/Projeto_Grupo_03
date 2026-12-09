package br.ufscar.streaming.controller;

import br.ufscar.streaming.domain.AudioTrack;
import br.ufscar.streaming.domain.CatalogImage;
import br.ufscar.streaming.domain.MediaStatus;
import br.ufscar.streaming.exception.ResourceNotFoundException;
import br.ufscar.streaming.security.UserDetailsImpl;
import br.ufscar.streaming.service.spec.IImageService;
import br.ufscar.streaming.service.spec.IStreamService;
import br.ufscar.streaming.service.spec.ITrackService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Endpoints de <b>mídia</b> (não são páginas): URL assinada, fluxo de áudio, registro de audição e imagens.
 * Devolvem bytes/JSON porque são consumidos pelo elemento {@code <audio>} e pelo player — por isso
 * este é o único {@code @RestController} da aplicação. Toda regra de negócio fica nos serviços.
 */
@RestController
public class MediaController {

    private static final List<String> QUALITIES = List.of("high", "medium", "low");

    @Autowired private ITrackService trackService;
    @Autowired private IStreamService streamService;
    @Autowired private IImageService imageService;

    /** Gera URL temporária assinada (HMAC-SHA256) para reprodução (RNF005). */
    @GetMapping("/stream/{trackId}/url")
    public Map<String, String> signedUrl(@PathVariable Long trackId,
                                         @RequestParam(defaultValue = "high") String quality) {
        AudioTrack track = trackService.buscarPorId(trackId);
        if (track.getStatus() != MediaStatus.ATIVO) {
            throw new ResourceNotFoundException("Faixa " + trackId);
        }
        if (track.getAudioFileKey() != null) {
            String token = streamService.gerarToken(trackId, "original");
            return Map.of("streamUrl", "/stream/" + trackId + "/original?token=" + token);
        }
        String q = QUALITIES.contains(quality) ? quality : "high";
        String token = streamService.gerarToken(trackId, q);
        return Map.of("streamUrl", "/stream/" + trackId + "/demo.wav?quality=" + q + "&token=" + token);
    }

    @GetMapping("/stream/{trackId}/original")
    public ResponseEntity<Resource> original(@PathVariable Long trackId, @RequestParam String token) {
        if (!streamService.tokenValido(trackId, "original", token)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        AudioTrack track = trackService.buscarReproduzivelOriginal(trackId);
        String contentType = switch (track.getAudioFormat()) {
            case "MP3" -> "audio/mpeg";
            case "FLAC" -> "audio/flac";
            default -> "audio/wav";
        };
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(contentType))
                .cacheControl(CacheControl.noStore()).body(trackService.lerAudioOriginal(track));
    }

    /** Faixas de demonstração (sem arquivo original): WAV sintetizado, com suporte a Range (RF012/RNF003). */
    @GetMapping("/stream/{trackId}/demo.wav")
    public ResponseEntity<Resource> demo(@PathVariable Long trackId, @RequestParam(defaultValue = "high") String quality,
                                         @RequestParam String token) {
        String q = QUALITIES.contains(quality) ? quality : "high";
        if (!streamService.tokenValido(trackId, q, token)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        AudioTrack track = trackService.buscarPorId(trackId);
        if (track.getStatus() != MediaStatus.ATIVO) {
            throw new ResourceNotFoundException("Faixa " + trackId);
        }
        return ResponseEntity.ok().contentType(MediaType.parseMediaType("audio/wav"))
                .cacheControl(CacheControl.noStore())
                .body(new ByteArrayResource(streamService.sintetizarWav(trackId, q)));
    }

    /** Registra uma audição; só conta estatística se ≥ 30 s (RF015/RF022). O usuário vem da sessão, não do cliente. */
    @PostMapping("/stream/{trackId}/reproducao")
    public Map<String, Object> registrar(@PathVariable Long trackId, @RequestParam int segundos,
                                         @AuthenticationPrincipal UserDetailsImpl principal) {
        boolean validada = trackService.registrarReproducao(principal.getId(), trackId, Math.max(0, segundos));
        return Map.of("validada", validada);
    }

    @GetMapping("/imagens/{id}")
    public ResponseEntity<byte[]> imagem(@PathVariable UUID id) {
        CatalogImage image = imageService.buscar(id).orElseThrow(() -> new ResourceNotFoundException("Imagem " + id));
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(image.getMime()))
                .cacheControl(CacheControl.maxAge(java.time.Duration.ofHours(1)).cachePrivate())
                .header("X-Content-Type-Options", "nosniff").body(image.getBytes());
    }
}
