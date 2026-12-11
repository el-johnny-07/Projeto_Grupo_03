# Roteiro de Testes — Lyra UFSCar (Plataforma de Streaming de Áudio)

Roteiro passo a passo para inicializar o projeto **pelo VS Code** e validar/demonstrar todas as funcionalidades da plataforma, cobrindo os 4 papéis RBAC (`OUVINTE`, `CRIADOR`, `MODERADOR` e `ADMINISTRADOR`), persistência em MySQL, segurança com Spring Security e testes automatizados.

---

## Preparação (Inicializando tudo pelo VS Code)

### Pré-requisitos
- **Java 17+** instalado.
- **Docker Desktop** aberto e com o motor ativo (*Engine running* no canto inferior esquerdo).
- No **VS Code**, extensão **Extension Pack for Java** instalada (inclui suporte a Java, Maven e executor de testes). *(Opcional: extensão **Container Tools / Docker** para subir o `docker-compose.yml` com clique direito.)*

### Passo a passo no VS Code

1. **Abrir o projeto:**
   - No VS Code, vá em **File → Open Folder...** (`Ctrl + K, Ctrl + O`) e abra a pasta:
     ```text
     Lyra-Streaming-UFSCar\plataforma-streaming-audio
     ```
     *(A pasta que contém `pom.xml` e `docker-compose.yml`.)*
   - Aguarde o VS Code carregar o projeto Java/Maven (canto inferior direito).

2. **Subir o banco MySQL 8:**
   - Abra o **Terminal integrado** do VS Code com ``Ctrl + ` `` (ou menu **Terminal → New Terminal**) e execute:
     ```powershell
     docker compose up -d
     ```
   - *(Alternativa visual, caso tenha a extensão Docker instalada: clique com o botão direito em `docker-compose.yml` no Explorer → **Compose Up**.)*

3. **Iniciar a aplicação Spring Boot:**
   - **Opção A (Botão Run — recomendada):**
     1. No Explorer à esquerda, abra `src/main/java/br/ufscar/streaming/StreamingApplication.java`.
     2. Clique em **Run** logo acima do método `public static void main` (ou no botão **▶ Run Java** no canto superior direito).
   - **Opção B (Pelo Terminal integrado do VS Code):**
     ```powershell
     mvn spring-boot:run
     ```
   - Aguarde aparecer **`Started StreamingApplication`** no console/terminal.
   - *(Para parar o servidor ao final: clique no botão **■ Stop** ou pressione `Ctrl + C` no terminal.)*

4. **Abrir a plataforma:**
   - Acesse **http://localhost:8080** no navegador.

5. **Contas de demonstração** (criadas automaticamente pelo seed; senha **`123456`** para todas):

| Papel | E-mail | Senha |
|---|---|---|
| **Ouvinte** | `joao.ouvinte@ufscar.br` | `123456` |
| **Criador** | `patrick.criador@ufscar.br` | `123456` |
| **Moderador** | `tiago.moderador@ufscar.br` | `123456` |
| **Administrador** | `admin@ufscar.br` | `123456` |

---

## Bloco 1 — Autenticação, Cadastro e Controle de Acesso (RBAC)

- [ ] **Proteção de rotas sem login:** acesse `http://localhost:8080/explorar` deslogado → deve redirecionar para `/login`.
- [ ] **Login inválido:** tente entrar com senha incorreta → deve exibir mensagem de erro (`/login?error`).
- [ ] **Cadastro de novo usuário:** clique em **Criar conta** (`/cadastro`), cadastre um usuário de teste (ex.: `teste@ufscar.br` / `123456`) e faça login → deve entrar automaticamente com o papel **OUVINTE**.
- [ ] **Controle de acesso (RBAC) no menu e no servidor:** faça login como **Ouvinte** (`joao.ouvinte@ufscar.br` / `123456`):
  - Confirme no menu lateral que **não aparecem** *Estúdio*, *Telemetria*, *Moderação* nem *Administração*.
  - Digite manualmente `/estudio`, `/moderacao` e `/admin` na barra de endereço → o servidor deve bloquear o acesso (**403 Forbidden**).

---

## Bloco 2 — Funcionalidades do Ouvinte (`joao.ouvinte@ufscar.br`)

- [ ] **Catálogo e Player Persistente (`/explorar`):**
  - Dê **Play** em *"Vento entre os Ipês"* ou *"Compilando Estrelas (Lo-Fi Study Mix)"*.
  - Navegue entre *Explorar → Busca → Artistas → Biblioteca* → o **áudio deve continuar tocando sem interrupção** (RNF001).
  - Pressione `F5` (recarregar página) → fila e posição de reprodução devem ser restauradas.
- [ ] **Internacionalização (PT/EN) e Tema Claro/Escuro:**
  - No cabeçalho, clique em **EN** e depois volte para **PT** → textos e menus mudam de idioma.
  - Clique no botão de **Tema** (`◐`) → alterna entre tema escuro e claro.
- [ ] **Busca no Banco (`/busca`):**
  - Pesquise termos como `lofi`, `podcast` ou `jazz` pela barra de busca.
  - Teste os filtros por **categoria** (*Música* / *Podcast*) e **tags**.
- [ ] **Artistas e Seguidores (`/artistas`):**
  - Siga ou deixe de seguir *"Aurora Boreal Sintética"*.
  - Recarregue a página (`F5`) → o estado e o contador de seguidores permanecem salvos no MySQL.
- [ ] **Biblioteca (`/biblioteca`):**
  - **Favoritos:** marque/desmarque uma faixa como favorita em `/explorar` e confira na lista de **Favoritos**.
  - **Playlists:**
    1. Crie uma nova playlist.
    2. Adicione 2 ou mais faixas.
    3. Tente adicionar novamente uma **faixa já presente na playlist** → deve exibir aviso recusando duplicata.
    4. Teste **reordenar** (subir/descer) e **remover** uma faixa.
    5. Alterne a visibilidade entre **Pública** e **Privada**.
  - **Histórico:** verifique se as faixas reproduzidas constam no histórico.
- [ ] **Conta (`/conta`):**
  - Edite nome ou biografia e salve → confirme a persistência após `F5`.
  - Envie uma **foto de perfil** → deve aparecer no cabeçalho.
  - *(Opcional)* Teste a alteração de senha na conta de teste `teste@ufscar.br`.
- [ ] **Denúncia (`/denuncias`):**
  - Abra o formulário de denúncia de uma faixa, preencha o motivo e a descrição e envie → confirme o aviso de envio para a fila de moderação.
- [ ] **Logout:** clique em **Sair** no cabeçalho → redireciona para `/login?logout`.

---

## Bloco 3 — Funcionalidades do Criador (`patrick.criador@ufscar.br`)

- [ ] **Menu por papel:** faça login como Criador e confirme que agora aparecem **Estúdio** e **Telemetria** (ainda sem *Moderação* e *Administração*).
- [ ] **Criar Artista e Álbum (`/artistas`):**
  - Acesse **Novo Artista** (`/artistas/novo`) e cadastre um artista de teste.
  - Adicione um **Álbum/EP** nesse artista (`/artistas/*/albuns`).
  - Volte em `/artistas` e confirme que ambos aparecem imediatamente a partir do banco de dados.
- [ ] **Estúdio (`/estudio`) — Validações e Publicação:**
  - **Validação negativa:** tente enviar uma capa com resolução **menor que 1400×1400 px** (ou áudio em formato inválido) → o servidor deve recusar e exibir alerta.
  - **Publicação válida:** envie uma faixa em `.mp3`, `.wav` ou `.flac` (com capa `≥ 1400×1400 px`, se optar por enviar imagem).
  - **Gerenciamento:** **renomeie** a faixa publicada, confira a atualização em `/explorar` e teste a **remoção** da faixa de teste.
- [ ] **Telemetria (`/telemetria`):**
  - Abra o painel e confira as métricas por faixa (total de reproduções, ouvintes únicos e gráficos em barras renderizados no servidor).

---

## Bloco 4 — Funcionalidades do Moderador (`tiago.moderador@ufscar.br`)

- [ ] **Fila de Moderação (`/moderacao`):**
  - Faça login como Moderador e acesse `/moderacao`.
  - Verifique a denúncia inicial do seed (*"Pulso Binário (Single Edit)"*) e a denúncia criada no Bloco 2.
  - Escreva um **parecer** e aplique uma **decisão** em uma denúncia.
  - Recarregue a página (`F5`) → o novo status e o parecer devem permanecer persistidos.

---

## Bloco 5 — Funcionalidades do Administrador (`admin@ufscar.br`)

- [ ] **Acesso completo:** faça login como Administrador e confirme acesso a todas as áreas (*Estúdio*, *Telemetria*, *Moderação* e *Administração*).
- [ ] **Alteração de papel em tempo real (`/admin`):**
  - Abra uma **aba anônima** logada como `teste@ufscar.br` (ou `joao.ouvinte@ufscar.br`).
  - Na aba do Admin, altere o papel desse usuário de **OUVINTE** para **CRIADOR** e salve.
  - Na aba anônima, dê apenas `F5` (sem fazer logout/login) → o menu e o acesso a *Estúdio* e *Telemetria* passam a valer imediatamente (`SessionRefreshFilter`).
- [ ] **Bloqueio de conta:**
  - Em `/admin`, marque `teste@ufscar.br` como **Bloqueado** e salve.
  - Na aba anônima, dê `F5` ou tente logar novamente → acesso bloqueado (`/login?blocked`).
  - Em seguida, desbloqueie a conta (e restaure os papéis originais, se desejar).
- [ ] **Auditoria:** role até a tabela de **Logs de Auditoria** em `/admin` e confirme que todas as ações realizadas ficaram registradas com autor, papel e descrição.
- [ ] **Backup:** clique em **Executar Backup** → exibe alerta de sucesso e gera o snapshot na pasta `./data/backups` (visível no Explorer do VS Code).

---

## Bloco 6 — Testes Automatizados (pelo VS Code)

Os testes usam **H2 em memória** e não dependem do MySQL.

- **Opção A (Visual, pelo painel Testing):**
  1. Clique no ícone de **Testing** (frasco de laboratório) na barra lateral esquerda do VS Code.
  2. Clique em **▶ Run Tests** no topo do painel para executar todos os testes.
- **Opção B (Pelo Terminal integrado do VS Code — ``Ctrl + ` ``):**
  ```powershell
  mvn test
  ```

- [ ] Confirmar que todos os **39 testes** passam (`Failures: 0, Errors: 0`), cobrindo:
  - Testes unitários da camada de serviço (`service/*Test` com JUnit 5 + Mockito);
  - Testes de sistema e integração (`StreamingSystemIntegrationTest` com `@SpringBootTest`, `MockMvc`, `spring-security-test` e H2 em memória): autenticação, RBAC, CSRF, dados dinâmicos do banco, busca, i18n, moderação e streaming assinado com HMAC.
