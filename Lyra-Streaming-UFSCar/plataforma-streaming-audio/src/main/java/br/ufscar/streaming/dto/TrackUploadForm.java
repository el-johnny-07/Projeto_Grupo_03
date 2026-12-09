package br.ufscar.streaming.dto;

import br.ufscar.streaming.domain.MediaCategory;
import br.ufscar.streaming.domain.ReleaseModality;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Metadados de publicação de uma obra sonora (UC01, RF005–RF007). O arquivo de áudio segue à parte (multipart). */
public class TrackUploadForm {

    @NotBlank(message = "{track.title.required}")
    @Size(max = 255, message = "{track.title.size}")
    private String title;

    @NotNull
    private MediaCategory category = MediaCategory.MUSICA;

    @NotNull
    private ReleaseModality modality = ReleaseModality.SINGLE;

    @NotBlank(message = "{track.authors.required}")
    @Size(max = 255)
    private String authors;

    @Size(max = 255)
    private String genre = "Independente";

    @Size(max = 255)
    private String tags = "independente";

    @Size(max = 1000)
    private String description = "";

    /** Perfil de artista ao qual a faixa será vinculada (opcional). */
    private Long artistId;

    @NotBlank
    private String audioFormat = "WAV";

    @Min(value = 1, message = "{track.bitrate.invalid}")
    private int bitrateKbps = 1411;

    @Min(value = 1, message = "{track.duration.invalid}")
    private int durationSeconds = 1;

    @Min(1900)
    @Max(2100)
    private int releaseYear = java.time.Year.now().getValue();

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public MediaCategory getCategory() { return category; }
    public void setCategory(MediaCategory category) { this.category = category; }
    public ReleaseModality getModality() { return modality; }
    public void setModality(ReleaseModality modality) { this.modality = modality; }
    public String getAuthors() { return authors; }
    public void setAuthors(String authors) { this.authors = authors; }
    public String getGenre() { return genre; }
    public void setGenre(String genre) { this.genre = genre; }
    public String getTags() { return tags; }
    public void setTags(String tags) { this.tags = tags; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Long getArtistId() { return artistId; }
    public void setArtistId(Long artistId) { this.artistId = artistId; }
    public String getAudioFormat() { return audioFormat; }
    public void setAudioFormat(String audioFormat) { this.audioFormat = audioFormat; }
    public int getBitrateKbps() { return bitrateKbps; }
    public void setBitrateKbps(int bitrateKbps) { this.bitrateKbps = bitrateKbps; }
    public int getDurationSeconds() { return durationSeconds; }
    public void setDurationSeconds(int durationSeconds) { this.durationSeconds = durationSeconds; }
    public int getReleaseYear() { return releaseYear; }
    public void setReleaseYear(int releaseYear) { this.releaseYear = releaseYear; }
}
