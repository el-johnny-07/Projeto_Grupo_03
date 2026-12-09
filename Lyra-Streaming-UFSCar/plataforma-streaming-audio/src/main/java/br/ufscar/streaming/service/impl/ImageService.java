package br.ufscar.streaming.service.impl;

import br.ufscar.streaming.dao.ICatalogImageDAO;
import br.ufscar.streaming.domain.CatalogImage;
import br.ufscar.streaming.exception.BusinessException;
import br.ufscar.streaming.service.spec.IImageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.io.IOException;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
@Transactional(readOnly = false)
public class ImageService implements IImageService {

    private static final long MAX_BYTES = 8L * 1024 * 1024;
    private static final long MAX_PIXELS = 24_000_000L;

    @Autowired
    private ICatalogImageDAO dao;

    @Override
    @Transactional(readOnly = true)
    public CatalogImage validar(MultipartFile file) {
        if (file == null || file.isEmpty() || file.getSize() > MAX_BYTES) {
            throw new BusinessException("erro.imagem.invalida");
        }
        try (var stream = file.getInputStream(); var input = new MemoryCacheImageInputStream(stream)) {
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                throw new BusinessException("erro.imagem.invalida");
            }
            var reader = readers.next();
            try {
                reader.setInput(input);
                String mime = switch (reader.getFormatName().toLowerCase(Locale.ROOT)) {
                    case "png" -> "image/png";
                    case "jpeg" -> "image/jpeg";
                    default -> throw new BusinessException("erro.imagem.invalida");
                };
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if ((long) width * height > MAX_PIXELS) {
                    throw new BusinessException("erro.imagem.grande");
                }
                if (reader.read(0) == null) {
                    throw new BusinessException("erro.imagem.invalida");
                }
                return new CatalogImage(mime, width, height, file.getBytes());
            } finally {
                reader.dispose();
            }
        } catch (IOException e) {
            throw new BusinessException("erro.imagem.invalida", e);
        }
    }

    @Override
    public String salvar(CatalogImage image) {
        return URL_PREFIX + dao.save(image).getId();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CatalogImage> buscar(UUID id) {
        return dao.findById(id);
    }

    @Override
    public void remover(String url) {
        if (url == null || !url.startsWith(URL_PREFIX)) {
            return;
        }
        try {
            dao.deleteById(UUID.fromString(url.substring(URL_PREFIX.length())));
        } catch (IllegalArgumentException ignored) {
            // URL com identificador inválido: nada a remover
        }
    }
}
