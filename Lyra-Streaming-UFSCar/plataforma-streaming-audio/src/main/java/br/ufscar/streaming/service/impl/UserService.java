package br.ufscar.streaming.service.impl;

import br.ufscar.streaming.dao.IArtistProfileDAO;
import br.ufscar.streaming.dao.IUserDAO;
import br.ufscar.streaming.domain.ArtistProfile;
import br.ufscar.streaming.domain.Role;
import br.ufscar.streaming.domain.User;
import br.ufscar.streaming.exception.BusinessException;
import br.ufscar.streaming.exception.ResourceNotFoundException;
import br.ufscar.streaming.service.spec.IAuditService;
import br.ufscar.streaming.service.spec.IImageService;
import br.ufscar.streaming.service.spec.IUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Optional;

@Service
@Transactional(readOnly = false)
public class UserService implements IUserService {

    @Autowired private IUserDAO userDAO;
    @Autowired private IArtistProfileDAO artistDAO;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private IImageService imageService;
    @Autowired private IAuditService auditService;

    @Override
    public User cadastrar(String fullName, String email, String rawPassword, Role role) {
        String normalizedEmail = email == null ? "" : email.trim().toLowerCase();
        if (fullName == null || fullName.isBlank() || normalizedEmail.isEmpty()
                || rawPassword == null || rawPassword.length() < 6) {
            throw new BusinessException("erro.cadastro.invalido");
        }
        if (userDAO.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new BusinessException("erro.email.duplicado");
        }
        Role effective = role == Role.CRIADOR ? Role.CRIADOR : Role.OUVINTE;
        User user = new User(fullName.trim(), normalizedEmail, passwordEncoder.encode(rawPassword), effective,
                "Membro da comunidade de streaming gratuito.");
        userDAO.save(user);
        auditService.registrar(user.getFullName(), effective.name(), "NOVO_CADASTRO", normalizedEmail,
                "Conta registrada com hash BCrypt (RF001/RNF006).");
        return user;
    }

    @Override
    @Transactional(readOnly = true)
    public User buscarPorId(Long id) {
        return userDAO.findById(id).orElseThrow(() -> new ResourceNotFoundException("Usuário " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<User> buscarPorEmail(String email) {
        return email == null ? Optional.empty() : userDAO.findByEmailIgnoreCase(email.trim());
    }

    @Override
    @Transactional(readOnly = true)
    public List<User> buscarTodos() {
        return userDAO.findAllByOrderByFullNameAsc();
    }

    @Override
    public User atualizarPerfil(Long userId, String fullName, String bio) {
        if (fullName == null || fullName.isBlank() || fullName.length() > 255
                || (bio != null && bio.length() > 600)) {
            throw new BusinessException("erro.perfil.invalido");
        }
        User user = buscarPorId(userId);
        user.setFullName(fullName.trim());
        user.setBio(bio == null ? "" : bio.trim());
        return userDAO.save(user);
    }

    @Override
    public void alterarSenha(Long userId, String currentPassword, String newPassword) {
        User user = buscarPorId(userId);
        if (currentPassword == null || !passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new BusinessException("erro.senha.atual");
        }
        if (newPassword == null || newPassword.length() < 6 || newPassword.length() > 72) {
            throw new BusinessException("erro.senha.curta");
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userDAO.save(user);
        auditService.registrar(user.getFullName(), user.getRole().name(), "ALTERACAO_SENHA", user.getEmail(),
                "Credencial redefinida pelo próprio usuário (RF003).");
    }

    @Override
    public void atualizarFoto(Long userId, MultipartFile picture) {
        var image = imageService.validar(picture);
        User user = userDAO.findByIdForUpdate(userId).orElseThrow(() -> new ResourceNotFoundException("Usuário " + userId));
        String previous = user.getProfilePictureUrl();
        user.setProfilePictureUrl(imageService.salvar(image));
        userDAO.save(user);
        imageService.remover(previous);
    }

    @Override
    public boolean alternarFavorito(Long userId, Long trackId) {
        User user = userDAO.findByIdForUpdate(userId).orElseThrow(() -> new ResourceNotFoundException("Usuário " + userId));
        boolean added = user.getFavoriteTrackIds().add(trackId);
        if (!added) {
            user.getFavoriteTrackIds().remove(trackId);
        }
        return added;
    }

    @Override
    public boolean alternarSeguirArtista(Long userId, Long artistId) {
        User user = userDAO.findByIdForUpdate(userId).orElseThrow(() -> new ResourceNotFoundException("Usuário " + userId));
        ArtistProfile artist = artistDAO.findById(artistId)
                .orElseThrow(() -> new ResourceNotFoundException("Artista " + artistId));
        boolean started = user.getFollowedArtistIds().add(artistId);
        if (started) {
            artist.setFollowersCount(artist.getFollowersCount() + 1);
        } else {
            user.getFollowedArtistIds().remove(artistId);
            artist.setFollowersCount(Math.max(0, artist.getFollowersCount() - 1));
        }
        return started;
    }

    @Override
    public User administrarConta(Long adminId, Long targetId, Role newRole, boolean blocked) {
        User admin = buscarPorId(adminId);
        if (admin.getRole() != Role.ADMINISTRADOR) {
            throw new AccessDeniedException("Apenas administradores");
        }
        User target = buscarPorId(targetId);
        boolean losesAdmin = target.getRole() == Role.ADMINISTRADOR && (newRole != Role.ADMINISTRADOR || blocked);
        if (losesAdmin && !target.isBlocked() && userDAO.countByRoleAndBlockedFalse(Role.ADMINISTRADOR) <= 1) {
            throw new BusinessException("erro.admin.ultimo");
        }
        target.setRole(newRole);
        target.setBlocked(blocked);
        userDAO.save(target);
        auditService.registrar(admin.getFullName(), "ADMINISTRADOR", "ALTERACAO_CONTA", target.getEmail(),
                "Novo papel: " + newRole + " | Bloqueado: " + blocked);
        return target;
    }
}
