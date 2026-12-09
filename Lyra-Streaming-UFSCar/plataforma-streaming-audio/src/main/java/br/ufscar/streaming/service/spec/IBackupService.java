package br.ufscar.streaming.service.spec;

import java.util.Map;

/** Rotina de cópia de segurança (RNF009). */
public interface IBackupService {

    /** Gera o snapshot e registra na auditoria. @return status e metadados do arquivo gerado. */
    Map<String, Object> executarBackup(String actorName, String actorRole);
}
