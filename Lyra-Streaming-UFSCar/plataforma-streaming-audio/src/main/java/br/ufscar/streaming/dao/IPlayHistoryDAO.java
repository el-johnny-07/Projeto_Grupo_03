package br.ufscar.streaming.dao;

import br.ufscar.streaming.domain.PlayHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** DAO do histórico de reprodução {@link PlayHistory}. */
public interface IPlayHistoryDAO extends JpaRepository<PlayHistory, Long> {

    List<PlayHistory> findTop50ByUserIdOrderByPlayedAtDesc(Long userId);

    /** Indica se o usuário já tem ao menos uma audição validada (>30s) da faixa (ouvinte único). */
    boolean existsByUserIdAndTrackIdAndValidatedOver30sTrue(Long userId, Long trackId);
}
