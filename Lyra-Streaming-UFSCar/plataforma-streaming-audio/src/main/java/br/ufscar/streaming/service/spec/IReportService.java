package br.ufscar.streaming.service.spec;

import br.ufscar.streaming.domain.AbuseReport;
import br.ufscar.streaming.dto.ReportForm;

import java.util.List;

/** Denúncias e moderação (UC04, RF024/RF025). */
public interface IReportService {

    AbuseReport criar(Long reporterId, ReportForm form);

    List<AbuseReport> listar();

    long contarPendentes();

    /** Delibera sobre uma denúncia: {@code SUSPENDER} ou {@code INDEFERIR}. */
    AbuseReport decidir(Long moderatorId, Long reportId, String decision, String technicalOpinion);
}
