package br.ufscar.streaming.service.impl;

import br.ufscar.streaming.dao.IAuditLogDAO;
import br.ufscar.streaming.domain.AuditLog;
import br.ufscar.streaming.service.spec.IAuditService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = false)
public class AuditService implements IAuditService {

    @Autowired
    private IAuditLogDAO dao;

    @Override
    public void registrar(String actorName, String actorRole, String action, String target, String details) {
        dao.save(new AuditLog(actorName, actorRole, action, target, details));
    }

    @Override
    @Transactional(readOnly = true)
    public List<AuditLog> listarRecentes() {
        return dao.findTop100ByOrderByTimestampDesc();
    }

    @Override
    @Transactional(readOnly = true)
    public long contar() {
        return dao.count();
    }
}
