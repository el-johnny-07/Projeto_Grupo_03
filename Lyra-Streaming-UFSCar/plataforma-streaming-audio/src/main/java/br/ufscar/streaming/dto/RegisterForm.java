package br.ufscar.streaming.dto;

import br.ufscar.streaming.domain.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Formulário de auto-cadastro (RF001). Somente os papéis OUVINTE e CRIADOR são permitidos. */
public class RegisterForm {

    @NotBlank(message = "{register.fullName.required}")
    @Size(max = 255, message = "{register.fullName.size}")
    private String fullName;

    @NotBlank(message = "{register.email.required}")
    @Email(message = "{register.email.invalid}")
    @Size(max = 255, message = "{register.email.size}")
    private String email;

    @NotBlank(message = "{register.password.size}")
    @Size(min = 6, max = 72, message = "{register.password.size}")
    private String password;

    private Role role = Role.OUVINTE;

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
}
