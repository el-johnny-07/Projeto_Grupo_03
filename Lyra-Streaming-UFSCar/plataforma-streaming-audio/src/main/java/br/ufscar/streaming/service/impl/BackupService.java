package br.ufscar.streaming.service.impl;

import br.ufscar.streaming.dao.*;
import br.ufscar.streaming.service.spec.IAuditService;
import br.ufscar.streaming.service.spec.IBackupService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class BackupService implements IBackupService {

    @Autowired private IUserDAO userDAO;
    @Autowired private IArtistProfileDAO artistDAO;
    @Autowired private IAlbumDAO albumDAO;
    @Autowired private IAudioTrackDAO trackDAO;
    @Autowired private IPlaylistDAO playlistDAO;
    @Autowired private IPlayHistoryDAO historyDAO;
    @Autowired private IAbuseReportDAO reportDAO;
    @Autowired private IAuditService auditService;

    @Value("${streaming.storage.backup-dir}")
    private String backupDir;

    /** Execução automática a cada 24 h (RNF009). */
    @Scheduled(fixedRate = 86_400_000, initialDelay = 60_000)
    public void backupAutomatico() {
        executarBackup("SISTEMA (CRON 24h)", "ADMINISTRADOR");
    }

    @Override
    @Transactional
    public Map<String, Object> executarBackup(String actorName, String actorRole) {
        Map<String, Object> result = new LinkedHashMap<>();
        try {
            Path dir = Path.of(backupDir);
            Files.createDirectories(dir);
            LocalDateTime now = LocalDateTime.now();
            String fileName = "snapshot_" + now.toString().replace(":", "-") + ".json";
            String summary = String.format(
                    "{\"timestamp\":\"%s\",\"users\":%d,\"artists\":%d,\"albums\":%d,\"tracks\":%d,\"playlists\":%d,\"history\":%d,\"reports\":%d}",
                    now, userDAO.count(), artistDAO.count(), albumDAO.count(), trackDAO.count(),
                    playlistDAO.count(), historyDAO.count(), reportDAO.count());
            Files.writeString(dir.resolve(fileName), summary, StandardCharsets.UTF_8);
            auditService.registrar(actorName, actorRole, "BACKUP", fileName, "Snapshot de consistência gravado (RNF009).");
            result.put("status", "OK");
            result.put("file", fileName);
            result.put("summary", summary);
        } catch (IOException e) {
            result.put("status", "ERRO");
            result.put("message", String.valueOf(e.getMessage()));
        }
        return result;
    }
}
