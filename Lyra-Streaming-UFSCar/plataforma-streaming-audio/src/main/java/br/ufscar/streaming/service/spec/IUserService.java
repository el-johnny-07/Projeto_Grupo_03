package br.ufscar.streaming.service.spec;

import br.ufscar.streaming.domain.Role;
import br.ufscar.streaming.domain.User;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Optional;

/** Regras de negócio de contas de usuário, perfil, favoritos e administração de papéis. */
public interface IUserService {

    /** Cadastra conta (RF001/UC06). Apenas OUVINTE e CRIADOR podem ser escolhidos no auto-cadastro. */
    User cadastrar(String fullName, String email, String rawPassword, Role role);

    User buscarPorId(Long id);

    Optional<User> buscarPorEmail(String email);

    List<User> buscarTodos();

    /** Atualiza nome e biografia do próprio usuário (RF004). */
    User atualizarPerfil(Long userId, String fullName, String bio);

    /** Troca de senha exigindo a senha atual (RF003). */
    void alterarSenha(Long userId, String currentPassword, String newPassword);

    void atualizarFoto(Long userId, MultipartFile picture);

    /** Marca/desmarca a faixa como favorita. @return {@code true} se passou a ser favorita. */
    boolean alternarFavorito(Long userId, Long trackId);

    /** Segue/deixa de seguir o artista. @return {@code true} se passou a seguir. */
    boolean alternarSeguirArtista(Long userId, Long artistId);

    /** Altera papel e/ou bloqueio de uma conta, protegendo o último administrador ativo (RF026/UC09). */
    User administrarConta(Long adminId, Long targetId, Role newRole, boolean blocked);
}
