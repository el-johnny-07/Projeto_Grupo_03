package br.ufscar.streaming.dao;

import br.ufscar.streaming.domain.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** DAO do livro de auditoria {@link AuditLog}. */
public interface IAuditLogDAO extends JpaRepository<AuditLog, Long> {

    List<AuditLog> findTop100ByOrderByTimestampDesc();
}
