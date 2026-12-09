package br.ufscar.streaming.service.spec;

/** Entrega segura de mídia: URLs assinadas (RNF005) e fluxo WAV de demonstração (RF012/RF014). */
public interface IStreamService {

    String gerarToken(Long trackId, String quality);

    boolean tokenValido(Long trackId, String quality, String token);

    /** Sintetiza um WAV PCM para faixas de demonstração sem arquivo original. */
    byte[] sintetizarWav(Long trackId, String quality);
}
