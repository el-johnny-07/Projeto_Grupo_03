package br.ufscar.streaming.service.spec;

import br.ufscar.streaming.domain.CatalogImage;
import org.springframework.web.multipart.MultipartFile;

import java.util.Optional;
import java.util.UUID;

/** Leitura, validação e armazenamento de imagens (capas e fotos de perfil). */
public interface IImageService {

    String URL_PREFIX = "/imagens/";

    /** Valida (JPEG/PNG, até 8 MB, até 24 MP) e devolve a imagem ainda não persistida. */
    CatalogImage validar(MultipartFile file);

    /** Persiste a imagem e devolve a URL pública interna ({@code /imagens/{uuid}}). */
    String salvar(CatalogImage image);

    Optional<CatalogImage> buscar(UUID id);

    /** Remove a imagem referenciada pela URL (ignora URLs que não sejam de imagem armazenada). */
    void remover(String url);
}
