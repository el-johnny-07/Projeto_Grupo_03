package br.ufscar.streaming.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Formulário de denúncia de violação autoral ou conduta imprópria (UC04, RF024). */
public class ReportForm {

    @NotNull
    private Long trackId;

    @NotBlank(message = "{report.reason.required}")
    @Size(max = 255)
    private String reason;

    @Size(max = 1000, message = "{report.description.size}")
    private String description = "";

    public Long getTrackId() { return trackId; }
    public void setTrackId(Long trackId) { this.trackId = trackId; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
