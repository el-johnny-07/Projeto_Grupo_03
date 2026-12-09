package br.ufscar.streaming.dao;

import br.ufscar.streaming.domain.AbuseReport;
import br.ufscar.streaming.domain.ReportStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** DAO das denúncias {@link AbuseReport}. */
public interface IAbuseReportDAO extends JpaRepository<AbuseReport, Long> {

    List<AbuseReport> findAllByOrderByCreatedAtDesc();

    List<AbuseReport> findByTrackIdAndStatus(Long trackId, ReportStatus status);

    long countByStatus(ReportStatus status);
}
