package br.ufscar.streaming.dao;

import br.ufscar.streaming.domain.CatalogImage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/** DAO das imagens (capas e fotos de perfil) {@link CatalogImage}. */
public interface ICatalogImageDAO extends JpaRepository<CatalogImage, UUID> {
}
