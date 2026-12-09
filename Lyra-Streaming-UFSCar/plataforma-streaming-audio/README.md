# Lyra UFSCar — Plataforma de Streaming e Compartilhamento de Áudio Gratuito

**Universidade Federal de São Carlos (UFSCar)** — Disciplina: Tópicos em Engenharia de Software
**Docente:** Prof. Dr. Delano Medeiros Beder

**Grupo 03:** João Pedro Elias (824565) · Patrick Ladeira Kachan (769211) · Tiago Felix Carrare (800149)

---

## 1. Arquitetura (MVC em camadas)

```
Navegador ──► Controller ──► Service (spec/impl, @Transactional) ──► DAO (Spring Data JPA) ──► MySQL
                 │
                 └──► View (Thymeleaf + layout dialect + fragmentos)
```

| Camada | Pacote / local | Responsabilidade |
|---|---|---|
| **View** | `resources/templates` | Páginas Thymeleaf renderizadas **no servidor** a partir do `Model` (nada fixo no HTML). `layout.html` + `fragments/` (cabeçalho, menu por papel, player, alertas, cartão de faixa). |
| **Controller** | `controller` | Um `@Controller` MVC por funcionalidade. Só conhecem **serviços** (`@Autowired`), nunca DAOs. |
| **Service** | `service.spec` / `service.impl` | Interfaces + implementações. Regras de negócio e **controle de transação**. Só os serviços acessam os DAOs. |
| **DAO** | `dao` | Interfaces `I*DAO` (Spring Data JPA). Busca do catálogo roda no banco (`Specification`). |
| **Domain** | `domain` | Entidades JPA e enums. |
| **Security** | `config/WebSecurityConfig`, `security` | Spring Security: login por e-mail, BCrypt, RBAC por papel, CSRF. |

Os componentes são conectados por **injeção de dependências** (`@Autowired`). O único `@RestController` é o `MediaController`, que entrega **mídia** (URL assinada, áudio, imagens e registro de audição) ao elemento `<audio>` — não é uma API de dados para uma SPA.

### Controle de acesso por papéis

| Rota | Papéis |
|---|---|
| `/explorar`, `/busca`, `/biblioteca`, `/artistas`, `/conta`, `/denuncias/**` | qualquer usuário autenticado |
| `/estudio/**`, `/telemetria/**`, `/artistas/novo`, `/artistas/*/albuns` | `CRIADOR`, `ADMINISTRADOR` |
| `/moderacao/**` | `MODERADOR`, `ADMINISTRADOR` |
| `/admin/**` | `ADMINISTRADOR` |

Alterações de papel/bloqueio feitas pelo administrador valem já na próxima requisição (`SessionRefreshFilter`). O menu lateral também só exibe o que o papel permite (`sec:authorize`); a proteção real é feita no servidor.

### Player persistente
O player fica fora da área trocada na navegação. `static/js/player.js` faz uma navegação "suave": busca a página **já renderizada pelo servidor** e substitui só `#app-content`/`#app-sidebar`, para o áudio não ser interrompido (RNF001). Se algo falhar, o navegador navega normalmente; ao recarregar, fila e posição são restauradas (`sessionStorage`).

---

## 2. Como executar

**Requisitos:** Java 17+, Maven 3.9+ e Docker (para o MySQL).

```bash
docker compose up -d          # sobe o MySQL 8 (banco "lyra", usuário root/root)
mvn spring-boot:run           # http://localhost:8080
```

Configuração por variáveis de ambiente (valores padrão entre parênteses):
`DB_URL`, `DB_USER` (root), `DB_PASSWORD` (root), `STREAM_HMAC_SECRET`, `AUDIO_DIR` (`./data/audio`), `BACKUP_DIR` (`./data/backups`), `SEED_ENABLED` (`true`).
**Em produção:** defina `STREAM_HMAC_SECRET`, desligue o seed (`SEED_ENABLED=false`) e use `DDL_AUTO=validate`.

### Usuários de demonstração (senha `123456`, criados pelo seed)

| Papel | E-mail |
|---|---|
| Ouvinte | `joao.ouvinte@ufscar.br` |
| Criador | `patrick.criador@ufscar.br` |
| Moderador | `tiago.moderador@ufscar.br` |
| Administrador | `admin@ufscar.br` |

### Testes
```bash
mvn test
```
Usam **H2 em memória** (somente escopo de teste; `src/test/resources/application.properties`) — não precisam do MySQL.
- `service/*Test` — unitários (JUnit 5 + Mockito) das regras de negócio.
- `StreamingSystemIntegrationTest` — sistema (`@SpringBootTest` + `MockMvc` + `spring-security-test`): autenticação, RBAC por papel, CSRF, conteúdo vindo do banco, busca, i18n, moderação e streaming assinado.

---

## 3. Funcionalidades
Cadastro/login e conta (perfil, foto, senha) · catálogo (início, busca por termo/categoria/tag) · artistas, álbuns e seguidores · biblioteca (playlists, favoritos, histórico) · estúdio do criador (upload WAV/FLAC/MP3 com validação de formato, bitrate e capa ≥ 1400×1400) · telemetria · denúncias e moderação · administração (papéis, bloqueio, auditoria, backup) · PT/EN · tema claro/escuro.
