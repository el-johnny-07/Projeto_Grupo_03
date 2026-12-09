package br.ufscar.streaming.service;

import br.ufscar.streaming.dao.IArtistProfileDAO;
import br.ufscar.streaming.dao.IUserDAO;
import br.ufscar.streaming.domain.Role;
import br.ufscar.streaming.domain.User;
import br.ufscar.streaming.exception.BusinessException;
import br.ufscar.streaming.service.impl.UserService;
import br.ufscar.streaming.service.spec.IAuditService;
import br.ufscar.streaming.service.spec.IImageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock private IUserDAO userDAO;
    @Mock private IArtistProfileDAO artistDAO;
    @Mock private IImageService imageService;
    @Mock private IAuditService auditService;
    @InjectMocks private UserService service;

    private final PasswordEncoder encoder = new BCryptPasswordEncoder();

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "passwordEncoder", encoder);
    }

    private User user(Long id, Role role, boolean blocked) {
        User u = new User("Nome", "u" + id + "@x.br", encoder.encode("123456"), role, "");
        u.setId(id);
        u.setBlocked(blocked);
        return u;
    }

    @Test
    @DisplayName("RF001/RNF006: cadastro grava senha com hash BCrypt e e-mail normalizado")
    void cadastroComHash() {
        when(userDAO.existsByEmailIgnoreCase("ana@x.br")).thenReturn(false);
        service.cadastrar("Ana", "  Ana@X.br ", "segredo1", Role.CRIADOR);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userDAO).save(captor.capture());
        User saved = captor.getValue();
        assertEquals("ana@x.br", saved.getEmail());
        assertNotEquals("segredo1", saved.getPasswordHash());
        assertTrue(encoder.matches("segredo1", saved.getPasswordHash()));
    }

    @Test
    @DisplayName("Auto-cadastro nunca concede papel privilegiado")
    void naoPermiteEscalarPapel() {
        when(userDAO.existsByEmailIgnoreCase("x@x.br")).thenReturn(false);
        service.cadastrar("X", "x@x.br", "segredo1", Role.ADMINISTRADOR);
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userDAO).save(captor.capture());
        assertEquals(Role.OUVINTE, captor.getValue().getRole());
    }

    @Test
    @DisplayName("UC06: e-mail duplicado é recusado")
    void emailDuplicado() {
        when(userDAO.existsByEmailIgnoreCase("dup@x.br")).thenReturn(true);
        BusinessException e = assertThrows(BusinessException.class,
                () -> service.cadastrar("Dup", "dup@x.br", "segredo1", Role.OUVINTE));
        assertEquals("erro.email.duplicado", e.getMessage());
        verify(userDAO, never()).save(any());
    }

    @Test
    @DisplayName("RF003: troca de senha exige a senha atual correta")
    void trocaDeSenha() {
        User u = user(1L, Role.OUVINTE, false);
        when(userDAO.findById(1L)).thenReturn(Optional.of(u));

        assertThrows(BusinessException.class, () -> service.alterarSenha(1L, "errada", "novasenha"));
        service.alterarSenha(1L, "123456", "novasenha");
        assertTrue(encoder.matches("novasenha", u.getPasswordHash()));
    }

    @Test
    @DisplayName("UC09: não é possível rebaixar nem bloquear o único administrador ativo")
    void protegeUltimoAdmin() {
        User admin = user(1L, Role.ADMINISTRADOR, false);
        when(userDAO.findById(1L)).thenReturn(Optional.of(admin));
        when(userDAO.countByRoleAndBlockedFalse(Role.ADMINISTRADOR)).thenReturn(1L);

        assertEquals("erro.admin.ultimo", assertThrows(BusinessException.class,
                () -> service.administrarConta(1L, 1L, Role.OUVINTE, false)).getMessage());
        assertEquals("erro.admin.ultimo", assertThrows(BusinessException.class,
                () -> service.administrarConta(1L, 1L, Role.ADMINISTRADOR, true)).getMessage());
    }

    @Test
    @DisplayName("UC09: com mais de um administrador ativo a alteração é permitida e auditada")
    void alteraPapelComVariosAdmins() {
        User admin = user(1L, Role.ADMINISTRADOR, false);
        User alvo = user(2L, Role.ADMINISTRADOR, false);
        when(userDAO.findById(1L)).thenReturn(Optional.of(admin));
        when(userDAO.findById(2L)).thenReturn(Optional.of(alvo));
        when(userDAO.countByRoleAndBlockedFalse(Role.ADMINISTRADOR)).thenReturn(2L);

        service.administrarConta(1L, 2L, Role.MODERADOR, false);

        assertEquals(Role.MODERADOR, alvo.getRole());
        verify(auditService).registrar(any(), eq("ADMINISTRADOR"), eq("ALTERACAO_CONTA"), any(), any());
    }

    @Test
    @DisplayName("Controle de acesso: não-administrador não administra contas")
    void somenteAdminAdministra() {
        when(userDAO.findById(3L)).thenReturn(Optional.of(user(3L, Role.MODERADOR, false)));
        assertThrows(AccessDeniedException.class, () -> service.administrarConta(3L, 4L, Role.OUVINTE, false));
    }

    @Test
    @DisplayName("Favoritos alternam entre adicionar e remover")
    void favoritos() {
        User u = user(1L, Role.OUVINTE, false);
        when(userDAO.findByIdForUpdate(1L)).thenReturn(Optional.of(u));
        assertTrue(service.alternarFavorito(1L, 5L));
        assertTrue(u.getFavoriteTrackIds().contains(5L));
        assertFalse(service.alternarFavorito(1L, 5L));
        assertFalse(u.getFavoriteTrackIds().contains(5L));
    }
}
