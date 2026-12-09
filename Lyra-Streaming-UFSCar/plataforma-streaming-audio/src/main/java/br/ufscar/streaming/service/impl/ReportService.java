package br.ufscar.streaming.service.impl;

import br.ufscar.streaming.dao.IAbuseReportDAO;
import br.ufscar.streaming.dao.IAudioTrackDAO;
import br.ufscar.streaming.dao.IUserDAO;
import br.ufscar.streaming.domain.*;
import br.ufscar.streaming.dto.ReportForm;
import br.ufscar.streaming.exception.BusinessException;
import br.ufscar.streaming.exception.ResourceNotFoundException;
import br.ufscar.streaming.service.spec.IAuditService;
import br.ufscar.streaming.service.spec.IReportService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional(readOnly = false)
public class ReportService implements IReportService {

    @Autowired private IAbuseReportDAO reportDAO;
    @Autowired private IAudioTrackDAO trackDAO;
    @Autowired private IUserDAO userDAO;
    @Autowired private IAuditService auditService;

    @Override
    public AbuseReport criar(Long reporterId, ReportForm form) {
        User reporter = userDAO.findById(reporterId).orElseThrow(() -> new ResourceNotFoundException("Usuário " + reporterId));
        AudioTrack track = trackDAO.findById(form.getTrackId())
                .orElseThrow(() -> new ResourceNotFoundException("Faixa " + form.getTrackId()));
        AbuseReport report = reportDAO.save(new AbuseReport(track.getId(), track.getTitle(), track.getAuthors(),
                reporter.getId(), reporter.getFullName(), form.getReason(),
                form.getDescription() == null ? "" : form.getDescription().trim()));
        auditService.registrar(reporter.getFullName(), reporter.getRole().name(), "NOVA_DENUNCIA", track.getTitle(),
                form.getReason());
        return report;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AbuseReport> listar() {
        return reportDAO.findAllByOrderByCreatedAtDesc();
    }

    @Override
    @Transactional(readOnly = true)
    public long contarPendentes() {
        return reportDAO.countByStatus(ReportStatus.PENDENTE);
    }

    @Override
    public AbuseReport decidir(Long moderatorId, Long reportId, String decision, String technicalOpinion) {
        User moderator = userDAO.findById(moderatorId).orElseThrow(() -> new ResourceNotFoundException("Usuário " + moderatorId));
        if (moderator.getRole() != Role.MODERADOR && moderator.getRole() != Role.ADMINISTRADOR) {
            throw new AccessDeniedException("Apenas moderadores");
        }
        AbuseReport report = reportDAO.findById(reportId).orElseThrow(() -> new ResourceNotFoundException("Denúncia " + reportId));
        if (report.getStatus() != ReportStatus.PENDENTE) {
            throw new BusinessException("erro.denuncia.jaresolvida");
        }
        String opinion = technicalOpinion == null || technicalOpinion.isBlank()
                ? "Parecer técnico registrado." : technicalOpinion.trim();
        AudioTrack track = trackDAO.findById(report.getTrackId()).orElse(null);
        if (track == null || track.getStatus() == MediaStatus.REMOVIDO) {
            report.setStatus(ReportStatus.ENCERRADA_PERDA_OBJETO);
            report.setTechnicalOpinion("Encerrada por perda de objeto: obra já havia sido excluída pelo autor (UC04).");
        } else if ("SUSPENDER".equalsIgnoreCase(decision)) {
            track.setStatus(MediaStatus.SUSPENSO);
            report.setStatus(ReportStatus.PROCEDENTE_SUSPENSO);
            report.setTechnicalOpinion(opinion);
        } else if ("INDEFERIR".equalsIgnoreCase(decision)) {
            report.setStatus(ReportStatus.INDEFERIDA_ARQUIVADA);
            report.setTechnicalOpinion(opinion);
        } else {
            throw new BusinessException("erro.denuncia.decisao");
        }
        report.setModeratorName(moderator.getFullName());
        report.setResolvedAt(LocalDateTime.now());
        auditService.registrar(moderator.getFullName(), moderator.getRole().name(),
                "DELIBERACAO_DENUNCIA_" + report.getStatus(), report.getTrackTitle(), report.getTechnicalOpinion());
        return report;
    }
}
