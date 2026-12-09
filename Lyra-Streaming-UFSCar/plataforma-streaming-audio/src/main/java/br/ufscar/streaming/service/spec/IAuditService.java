package br.ufscar.streaming.service.spec;

import br.ufscar.streaming.domain.AuditLog;

import java.util.List;

/** Livro eletrônico de auditoria (UC09). */
public interface IAuditService {

    void registrar(String actorName, String actorRole, String action, String target, String details);

    List<AuditLog> listarRecentes();

    long contar();
}
