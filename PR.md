# Refatoração: arquitetura MVC em camadas, Spring Security e MySQL

Responde à avaliação do professor (nota 6,00). Cada ponto levantado e o que foi feito:

| Apontamento | O que mudou |
|---|---|
| **H2 em arquivo → SGBD mais robusto** | Banco passou a ser **MySQL 8** (`docker-compose.yml`). Credenciais/segredos por variáveis de ambiente. H2 ficou apenas no escopo de **teste**. |
| **Spring Security sem controle por papéis** | `WebSecurityConfig` com RBAC (OUVINTE, CRIADOR, MODERADOR, ADMINISTRADOR), login por e-mail, BCrypt, CSRF e bloqueio de contas. Papel/bloqueio alterados valem na requisição seguinte. |
| **Não segue MVC; view única = SPA** | O `index.html` de 2.286 linhas foi eliminado. Agora são **páginas Thymeleaf por funcionalidade** com `layout:decorate` e fragmentos, renderizadas no servidor. |
| **Dados "fixos" no HTML (artistas etc.)** | Nenhum dado fixo nas views. Teste de sistema renomeia um artista no banco e verifica que a página reflete a mudança. |
| **Só 2 controladores; REST em vez de MVC** | `ApiController` (609 linhas, REST) e `WebMvcController` substituídos por 11 controladores MVC: Auth, Explorar, Busca, Artista, Biblioteca, Estudio, Telemetria, Denuncia, Moderacao, Admin, Conta. Todas as funcionalidades (playlists, seguir artista, álbuns, moderação, admin, backup) agora **persistem no banco** — antes várias só alteravam o estado do navegador. |
| **Controller → Service → DAO** | Interfaces em `service/spec`, implementações em `service/impl` com `@Transactional`. Controladores só conhecem serviços; só serviços acessam DAOs (`repository` → `dao`, `I*DAO`). |
| **Injeção de dependências (`@Autowired`)** | Adotada em controladores, serviços e configuração. |
| **Um único commit** | A refatoração está em commits temáticos nesta branch. |

## Outras correções feitas no caminho
- Regras no servidor em vez de confiar no cliente: usuário da audição vem da **sessão** (antes vinha no corpo da requisição); capa ≥ 1400×1400 é medida na **imagem enviada** (antes era um número informado pelo cliente).
- "Ouvintes únicos" agora conta ouvintes distintos (antes somava +1 a cada audição).
- Backup/segredo HMAC: sem "assinatura de fallback" insegura; segredo obrigatório.
- Seed usa os IDs reais gerados (antes presumia IDs 1..5).
- `target/` removido do versionamento; `.gitignore` adicionado.
- Testes antigos (de `PlatformService`/`ApiController`) substituídos por testes das novas camadas.

## Limitações conhecidas
- A confirmação de "reinserir faixa duplicada" em playlist virou aviso (a faixa duplicada é recusada).
- O gráfico de telemetria (Chart.js/CDN) virou barras Bootstrap renderizadas no servidor; o filtro 7d foi removido (não havia dado real para sustentá-lo).
- Relações entre entidades ainda por `Long` (sem `@ManyToOne`) — candidato à próxima refatoração.
- `playsLast24h` não é zerado/rolado automaticamente.

## Como validar
`docker compose up -d && mvn spring-boot:run` e `mvn test` (ver README).
