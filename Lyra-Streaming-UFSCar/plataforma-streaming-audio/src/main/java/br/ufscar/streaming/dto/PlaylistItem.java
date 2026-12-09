package br.ufscar.streaming.dto;

import br.ufscar.streaming.domain.AudioTrack;

/** Faixa de uma playlist com a sua posição original (necessária para mover/remover mesmo quando há faixas suspensas). */
public record PlaylistItem(int index, AudioTrack track) {
}
