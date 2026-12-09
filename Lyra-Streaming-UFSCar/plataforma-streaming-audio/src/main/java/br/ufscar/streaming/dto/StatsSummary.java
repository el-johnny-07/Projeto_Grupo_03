package br.ufscar.streaming.dto;

import java.util.List;

/** Consolidado de telemetria do criador (RF022): totais e detalhamento por faixa. */
public record StatsSummary(long totalPlays, long totalUniqueListeners, double averageRetention,
                           long maxPlays, List<TrackStat> tracks) {
}
