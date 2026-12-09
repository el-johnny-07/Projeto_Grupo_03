package br.ufscar.streaming.dao;

import br.ufscar.streaming.domain.Role;
import br.ufscar.streaming.domain.User;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

/**
 * DAO (Spring Data JPA) da entidade {@link User}. Acessado exclusivamente pela camada de serviço,
 * que é quem controla as transações.
 */
public interface IUserDAO extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    List<User> findAllByOrderByFullNameAsc();

    long countByRoleAndBlockedFalse(Role role);

    /** Leitura com lock pessimista para alterações concorrentes de favoritos/foto. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.id = :id")
    Optional<User> findByIdForUpdate(Long id);
}
