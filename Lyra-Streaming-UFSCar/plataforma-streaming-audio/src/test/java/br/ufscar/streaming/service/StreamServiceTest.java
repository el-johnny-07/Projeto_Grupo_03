package br.ufscar.streaming.service;

import br.ufscar.streaming.service.impl.StreamService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class StreamServiceTest {

    private StreamService service;

    @BeforeEach
    void setUp() {
        service = new StreamService();
        ReflectionTestUtils.setField(service, "hmacSecret", "segredo-de-teste");
    }

    @Test
    @DisplayName("RNF005: token assinado é válido para a mesma faixa/qualidade")
    void tokenValido() {
        String token = service.gerarToken(7L, "high");
        assertTrue(service.tokenValido(7L, "high", token));
    }

    @Test
    @DisplayName("RNF005: token não vale para outra faixa, outra qualidade ou se adulterado")
    void tokenInvalido() {
        String token = service.gerarToken(7L, "high");
        assertFalse(service.tokenValido(8L, "high", token));
        assertFalse(service.tokenValido(7L, "low", token));
        assertFalse(service.tokenValido(7L, "high", token + "x"));
        assertFalse(service.tokenValido(7L, "high", null));
        assertFalse(service.tokenValido(7L, "high", "abc"));
    }

    @Test
    @DisplayName("RNF005: token expirado é rejeitado")
    void tokenExpirado() {
        assertFalse(service.tokenValido(7L, "high", "1.assinaturaqualquer"));
    }

    @Test
    @DisplayName("Segredo ausente falha explicitamente (sem assinatura 'fallback' insegura)")
    void semSegredo() {
        ReflectionTestUtils.setField(service, "hmacSecret", " ");
        assertThrows(IllegalStateException.class, () -> service.gerarToken(1L, "high"));
    }

    @Test
    @DisplayName("RF012/RF014: WAV sintetizado tem cabeçalho RIFF/WAVE e tamanho coerente com a qualidade")
    void wavSintetizado() {
        byte[] high = service.sintetizarWav(1L, "high");
        byte[] low = service.sintetizarWav(1L, "low");
        assertEquals("RIFF", new String(high, 0, 4, StandardCharsets.US_ASCII));
        assertEquals("WAVE", new String(high, 8, 4, StandardCharsets.US_ASCII));
        assertTrue(high.length > low.length);
    }
}
