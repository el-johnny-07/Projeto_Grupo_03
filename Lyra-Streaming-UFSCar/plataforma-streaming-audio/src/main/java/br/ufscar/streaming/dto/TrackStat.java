package br.ufscar.streaming.dto;

/** Indicadores de uma faixa para a tela de telemetria. */
public record TrackStat(String title, long plays, long uniqueListeners, double retentionPercent) {
}
