package br.ufscar.streaming.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Formulário de criação de perfil de artista. */
public class ArtistForm {

    @NotBlank(message = "{artist.name.required}")
    @Size(max = 255)
    private String artisticName;

    @NotBlank(message = "{artist.genres.required}")
    @Size(max = 255)
    private String genres;

    @Size(max = 1200)
    private String biography = "";

    public String getArtisticName() { return artisticName; }
    public void setArtisticName(String artisticName) { this.artisticName = artisticName; }
    public String getGenres() { return genres; }
    public void setGenres(String genres) { this.genres = genres; }
    public String getBiography() { return biography; }
    public void setBiography(String biography) { this.biography = biography; }
}
