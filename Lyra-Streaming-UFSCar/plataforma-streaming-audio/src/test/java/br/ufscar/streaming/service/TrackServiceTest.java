package br.ufscar.streaming.service;

import br.ufscar.streaming.dao.IAbuseReportDAO;
import br.ufscar.streaming.dao.IAudioTrackDAO;
import br.ufscar.streaming.dao.IPlayHistoryDAO;
import br.ufscar.streaming.dao.IUserDAO;
import br.ufscar.streaming.domain.*;
import br.ufscar.streaming.exception.BusinessException;
import br.ufscar.streaming.service.impl.TrackService;
import br.ufscar.streaming.service.spec.IAuditService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TrackServiceTest {

    @Mock private IAudioTrackDAO trackDAO;
    @Mock private IUserDAO userDAO;
    @Mock private IPlayHistoryDAO historyDAO;
    @Mock private IAbuseReportDAO reportDAO;
    @Mock private IAuditService auditService;
    @InjectMocks private TrackService service;

    private AudioTrack track(Long creatorId) {
        AudioTrack t = new AudioTrack("Faixa", MediaCategory.MUSICA, ReleaseModality.SINGLE, "Autor", null, null, null,
                "Rock", 2026, "", "tag", "WAV", 1411, 0, 0, "grad-emerald", 100, 1, 0, 0, 0, 0, creatorId);
        t.setId(10L);
        return t;
    }

    private User user(Long id, Role role) {
        User u = new User("Nome", "n" + id + "@x.br", "hash", role, "");
        u.setId(id);
        return u;
    }

    @Test
    @DisplayName("RF005: aceita WAV, FLAC e MP3 >= 320 kbps; capa >= 1400x1400")
    void aceitaFormatosValidos() {
        assertDoesNotThrow(() -> service.validarSubmissao("WAV", 1411, 1400, 1400));
        assertDoesNotThrow(() -> service.validarSubmissao("flac", 900, null, null));
        assertDoesNotThrow(() -> service.validarSubmissao("MP3", 320, 2000, 2000));
    }

    @Test
    @DisplayName("RF005/RF006: rejeita formato inválido, MP3 < 320 kbps e capa pequena")
    void rejeitaInvalidos() {
        assertEquals("erro.audio.formato", assertThrows(BusinessException.class,
                () -> service.validarSubmissao("OGG", 320, null, null)).getMessage());
        assertEquals("erro.audio.bitrate", assertThrows(BusinessException.class,
                () -> service.validarSubmissao("MP3", 128, null, null)).getMessage());
        assertEquals("erro.capa.resolucao", assertThrows(BusinessException.class,
                () -> service.validarSubmissao("WAV", 1411, 800, 800)).getMessage());
    }

    @Test
    @DisplayName("RF015: audição < 30s é registrada no histórico, mas não conta estatística")
    void audicaoCurtaNaoContabiliza() {
        AudioTrack t = track(2L);
        when(trackDAO.findById(10L)).thenReturn(Optional.of(t));
        assertFalse(service.registrarReproducao(1L, 10L, 12));
        assertEquals(0, t.getPlaysTotal());
        verify(historyDAO).save(any(PlayHistory.class));
    }

    @Test
    @DisplayName("RF022: audição >= 30s soma execução; ouvinte único só na primeira vez")
    void audicaoValidaContabilizaOuvinteUnico() {
        AudioTrack t = track(2L);
        when(trackDAO.findById(10L)).thenReturn(Optional.of(t));
        when(historyDAO.existsByUserIdAndTrackIdAndValidatedOver30sTrue(1L, 10L)).thenReturn(false, true);

        assertTrue(service.registrarReproducao(1L, 10L, 45));
        assertTrue(service.registrarReproducao(1L, 10L, 45));

        assertEquals(2, t.getPlaysTotal());
        assertEquals(1, t.getUniqueListeners());
    }

    @Test
    @DisplayName("RF008/UC04: autor remove a faixa e denúncias pendentes são encerradas por perda de objeto")
    void removerEncerraDenuncias() {
        AudioTrack t = track(2L);
        AbuseReport rep = new AbuseReport(10L, "Faixa", "Autor", 3L, "Ouvinte", "motivo", "desc");
        when(trackDAO.findById(10L)).thenReturn(Optional.of(t));
        when(userDAO.findById(2L)).thenReturn(Optional.of(user(2L, Role.CRIADOR)));
        when(reportDAO.findByTrackIdAndStatus(10L, ReportStatus.PENDENTE)).thenReturn(List.of(rep));

        service.remover(2L, 10L);

        assertEquals(MediaStatus.REMOVIDO, t.getStatus());
        assertEquals(ReportStatus.ENCERRADA_PERDA_OBJETO, rep.getStatus());
        assertNotNull(rep.getResolvedAt());
    }

    @Test
    @DisplayName("Controle de acesso: outro criador não pode remover nem renomear a faixa")
    void outroCriadorNaoRemove() {
        when(trackDAO.findById(10L)).thenReturn(Optional.of(track(2L)));
        when(userDAO.findById(5L)).thenReturn(Optional.of(user(5L, Role.CRIADOR)));
        assertThrows(AccessDeniedException.class, () -> service.remover(5L, 10L));
        assertThrows(AccessDeniedException.class, () -> service.renomear(5L, 10L, "Novo"));
    }

    @Test
    @DisplayName("Administrador pode renomear faixa de outro criador")
    void adminRenomeia() {
        AudioTrack t = track(2L);
        when(trackDAO.findById(10L)).thenReturn(Optional.of(t));
        when(userDAO.findById(9L)).thenReturn(Optional.of(user(9L, Role.ADMINISTRADOR)));
        service.renomear(9L, 10L, "  Novo título ");
        assertEquals("Novo título", t.getTitle());
    }
}
