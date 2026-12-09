package br.ufscar.streaming;

import br.ufscar.streaming.dao.IAbuseReportDAO;
import br.ufscar.streaming.dao.IArtistProfileDAO;
import br.ufscar.streaming.dao.IAudioTrackDAO;
import br.ufscar.streaming.dao.IUserDAO;
import br.ufscar.streaming.domain.ArtistProfile;
import br.ufscar.streaming.domain.AudioTrack;
import br.ufscar.streaming.domain.MediaStatus;
import br.ufscar.streaming.domain.ReportStatus;
import br.ufscar.streaming.security.UserDetailsImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Testes de sistema da arquitetura MVC em camadas com Spring Security (banco H2 em memória).
 * Os usuários vêm da carga inicial ({@code DataInitializer}), senha "123456".
 */
@SpringBootTest
@AutoConfigureMockMvc
class StreamingSystemIntegrationTest {

    private static final String OUVINTE = "joao.ouvinte@ufscar.br";
    private static final String CRIADOR = "patrick.criador@ufscar.br";
    private static final String MODERADOR = "tiago.moderador@ufscar.br";
    private static final String ADMIN = "admin@ufscar.br";

    @Autowired private MockMvc mockMvc;
    @Autowired private IArtistProfileDAO artistDAO;
    @Autowired private IAudioTrackDAO trackDAO;
    @Autowired private IUserDAO userDAO;
    @Autowired private IAbuseReportDAO reportDAO;

    // ---------------------------------------------------------------- autenticação

    @Test
    @DisplayName("Anônimo é redirecionado ao login; /login e /cadastro são públicos")
    void anonimoVaiParaLogin() throws Exception {
        mockMvc.perform(get("/explorar")).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
        mockMvc.perform(get("/login")).andExpect(status().isOk()).andExpect(view().name("login"));
        mockMvc.perform(get("/cadastro")).andExpect(status().isOk()).andExpect(view().name("registro"));
    }

    @Test
    @DisplayName("Login com BCrypt: credenciais corretas autenticam; erradas voltam ao login")
    void login() throws Exception {
        mockMvc.perform(formLogin("/login").user("email", OUVINTE).password("123456"))
                .andExpect(authenticated().withUsername(OUVINTE));
        mockMvc.perform(formLogin("/login").user("email", OUVINTE).password("errada"))
                .andExpect(unauthenticated()).andExpect(redirectedUrl("/login?error"));
    }

    @Test
    @DisplayName("Conta bloqueada não consegue entrar")
    @Transactional
    void contaBloqueada() throws Exception {
        var u = userDAO.findByEmailIgnoreCase(OUVINTE).orElseThrow();
        u.setBlocked(true);
        userDAO.saveAndFlush(u);
        mockMvc.perform(formLogin("/login").user("email", OUVINTE).password("123456"))
                .andExpect(unauthenticated()).andExpect(redirectedUrl("/login?blocked"));
    }

    @Test
    @DisplayName("UC06: cadastro cria conta; e-mail duplicado e senha curta voltam ao formulário com erro")
    void cadastro() throws Exception {
        String email = "novo." + System.nanoTime() + "@ufscar.br";
        mockMvc.perform(post("/cadastro").with(csrf()).param("fullName", "Novo Usuário")
                        .param("email", email).param("password", "senha123").param("role", "OUVINTE"))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login"));
        mockMvc.perform(post("/cadastro").with(csrf()).param("fullName", "Outro")
                        .param("email", email).param("password", "senha123").param("role", "OUVINTE"))
                .andExpect(status().isOk()).andExpect(view().name("registro"))
                .andExpect(model().attributeHasFieldErrors("registerForm", "email"));
        mockMvc.perform(post("/cadastro").with(csrf()).param("fullName", "Curta")
                        .param("email", "curta@ufscar.br").param("password", "123"))
                .andExpect(view().name("registro"))
                .andExpect(model().attributeHasFieldErrors("registerForm", "password"));
    }

    @Test
    @DisplayName("CSRF: POST sem token é negado")
    @WithUserDetails(OUVINTE)
    void csrfObrigatorio() throws Exception {
        mockMvc.perform(post("/biblioteca/favoritos/1")).andExpect(status().isForbidden());
    }

    // ---------------------------------------------------------------- controle de acesso por papéis

    @Test
    @DisplayName("OUVINTE acessa catálogo, mas não estúdio, telemetria, moderação nem administração")
    @WithUserDetails(OUVINTE)
    void ouvinte() throws Exception {
        for (String ok : new String[]{"/explorar", "/busca", "/biblioteca", "/artistas", "/conta"}) {
            mockMvc.perform(get(ok)).andExpect(status().isOk());
        }
        for (String negado : new String[]{"/estudio", "/telemetria", "/moderacao", "/admin", "/artistas/novo"}) {
            mockMvc.perform(get(negado)).andExpect(status().isForbidden());
        }
    }

    @Test
    @DisplayName("CRIADOR acessa estúdio e telemetria, mas não moderação/administração")
    @WithUserDetails(CRIADOR)
    void criador() throws Exception {
        mockMvc.perform(get("/estudio")).andExpect(status().isOk()).andExpect(view().name("estudio"));
        mockMvc.perform(get("/telemetria")).andExpect(status().isOk()).andExpect(model().attributeExists("stats"));
        mockMvc.perform(get("/moderacao")).andExpect(status().isForbidden());
        mockMvc.perform(get("/admin")).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("MODERADOR acessa a fila de moderação, mas não a administração")
    @WithUserDetails(MODERADOR)
    void moderador() throws Exception {
        mockMvc.perform(get("/moderacao")).andExpect(status().isOk()).andExpect(model().attributeExists("denuncias"));
        mockMvc.perform(get("/admin")).andExpect(status().isForbidden());
        mockMvc.perform(get("/estudio")).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("ADMINISTRADOR acessa todas as áreas")
    @WithUserDetails(ADMIN)
    void administrador() throws Exception {
        mockMvc.perform(get("/admin")).andExpect(status().isOk())
                .andExpect(model().attributeExists("usuarios", "logs"));
        for (String ok : new String[]{"/moderacao", "/estudio", "/telemetria"}) {
            mockMvc.perform(get(ok)).andExpect(status().isOk());
        }
    }

    @Test
    @DisplayName("UC09: administrador não consegue rebaixar o único administrador ativo")
    @WithUserDetails(ADMIN)
    @Transactional
    void ultimoAdmin() throws Exception {
        Long adminId = userDAO.findByEmailIgnoreCase(ADMIN).orElseThrow().getId();
        mockMvc.perform(post("/admin/usuarios/" + adminId).with(csrf()).param("papel", "OUVINTE"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("fail", "erro.admin.ultimo"));
    }

    // ---------------------------------------------------------------- conteúdo vem do banco (crítica do professor)

    @Test
    @DisplayName("Artistas exibidos refletem o banco: renomear no banco muda a página")
    @WithUserDetails(OUVINTE)
    @Transactional
    void artistasVemDoBanco() throws Exception {
        mockMvc.perform(get("/artistas")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Horizonte Acústico")));

        ArtistProfile artista = artistDAO.findAllByOrderByArtisticNameAsc().get(0);
        artista.setArtisticName("Nome Alterado Direto No Banco");
        artistDAO.saveAndFlush(artista);

        mockMvc.perform(get("/artistas")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Nome Alterado Direto No Banco")));
    }

    @Test
    @DisplayName("Página inicial lista faixas do banco; busca filtra no banco")
    @WithUserDetails(OUVINTE)
    void catalogoEBusca() throws Exception {
        mockMvc.perform(get("/explorar")).andExpect(status().isOk())
                .andExpect(model().attributeExists("recentes", "maisOuvidas"))
                .andExpect(content().string(containsString("Vento entre os Ipês")));
        mockMvc.perform(get("/busca").param("q", "lo-fi")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Compilando Estrelas")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Vento entre os Ipês"))));
        mockMvc.perform(get("/busca").param("categoria", "PODCAST")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Arquitetura MVC")));
    }

    @Test
    @DisplayName("Internacionalização: ?lang=en troca os textos renderizados")
    @WithUserDetails(OUVINTE)
    void i18n() throws Exception {
        mockMvc.perform(get("/explorar").param("lang", "en")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Recently added")));
        mockMvc.perform(get("/explorar").param("lang", "pt")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Adicionadas recentemente")));
    }

    // ---------------------------------------------------------------- funcionalidades persistidas

    @Test
    @DisplayName("Favoritar alterna o estado no banco; playlist criada aparece na biblioteca")
    @WithUserDetails(OUVINTE)
    @Transactional
    void favoritosEPlaylists() throws Exception {
        AudioTrack t = trackDAO.findAll().get(1); // não é favorita na carga inicial do ouvinte
        mockMvc.perform(post("/biblioteca/favoritos/" + t.getId()).with(csrf()).header("Referer", "http://localhost/explorar"))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/explorar"));
        assertTrue(userDAO.findByEmailIgnoreCase(OUVINTE).orElseThrow().getFavoriteTrackIds().contains(t.getId()));

        mockMvc.perform(post("/biblioteca/favoritos/" + t.getId()).with(csrf())).andExpect(status().is3xxRedirection());
        assertFalse(userDAO.findByEmailIgnoreCase(OUVINTE).orElseThrow().getFavoriteTrackIds().contains(t.getId()));

        mockMvc.perform(post("/biblioteca/playlists").with(csrf()).param("nome", "Minha nova").param("descricao", "x"))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/biblioteca")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Minha nova")));
    }

    @Test
    @DisplayName("Seguir artista atualiza o contador de seguidores")
    @WithUserDetails(CRIADOR)
    @Transactional
    void seguirArtista() throws Exception {
        ArtistProfile a = artistDAO.findAllByOrderByArtisticNameAsc().stream()
                .filter(x -> x.getArtisticName().startsWith("Podcast")).findFirst().orElseThrow();
        int antes = a.getFollowersCount();
        mockMvc.perform(post("/artistas/" + a.getId() + "/seguir").with(csrf()))
                .andExpect(status().is3xxRedirection());
        artistDAO.flush();
        assertEquals(antes + 1, artistDAO.findById(a.getId()).orElseThrow().getFollowersCount());
    }

    @Test
    @DisplayName("UC04: ouvinte denuncia; moderador suspende a obra e a faixa sai do catálogo")
    @Transactional
    void denunciaEModeracao() throws Exception {
        AudioTrack t = trackDAO.findAll().get(0);
        long antes = reportDAO.count();

        mockMvc.perform(post("/denuncias").with(csrf()).with(as(OUVINTE))
                        .param("trackId", String.valueOf(t.getId())).param("reason", "Plágio").param("description", "x"))
                .andExpect(status().is3xxRedirection());
        assertEquals(antes + 1, reportDAO.count());

        var denuncia = reportDAO.findAllByOrderByCreatedAtDesc().get(0);
        mockMvc.perform(post("/moderacao/" + denuncia.getId() + "/decidir").with(csrf()).with(as(MODERADOR))
                        .param("decisao", "SUSPENDER").param("parecer", "Procedente"))
                .andExpect(status().is3xxRedirection());

        assertEquals(MediaStatus.SUSPENSO, trackDAO.findById(t.getId()).orElseThrow().getStatus());
        assertEquals(ReportStatus.PROCEDENTE_SUSPENSO, reportDAO.findById(denuncia.getId()).orElseThrow().getStatus());
        mockMvc.perform(get("/denuncias/nova").param("faixa", String.valueOf(t.getId())).with(as(OUVINTE)))
                .andExpect(status().isOk()).andExpect(view().name("denuncia"));
    }

    @Test
    @DisplayName("Ouvinte não consegue decidir denúncia (403)")
    @WithUserDetails(OUVINTE)
    void ouvinteNaoModera() throws Exception {
        mockMvc.perform(post("/moderacao/1/decidir").with(csrf()).param("decisao", "SUSPENDER"))
                .andExpect(status().isForbidden());
    }

    private org.springframework.test.web.servlet.request.RequestPostProcessor as(String email) {
        return org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user(
                new UserDetailsImpl(userDAO.findByEmailIgnoreCase(email).orElseThrow()));
    }

    // ---------------------------------------------------------------- streaming seguro

    @Test
    @DisplayName("RNF005: URL assinada permite reproduzir; token adulterado é negado")
    @WithUserDetails(OUVINTE)
    void streamAssinado() throws Exception {
        AudioTrack t = trackDAO.findAll().get(0);
        String json = mockMvc.perform(get("/stream/" + t.getId() + "/url"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.streamUrl").exists())
                .andReturn().getResponse().getContentAsString();
        String url = com.jayway.jsonpath.JsonPath.read(json, "$.streamUrl");

        mockMvc.perform(get(url)).andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.parseMediaType("audio/wav")));
        mockMvc.perform(get(url + "x")).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("RF015/RF022: audição de 30s+ é validada e registrada com o usuário da sessão")
    @WithUserDetails(OUVINTE)
    void audicaoValidada() throws Exception {
        AudioTrack t = trackDAO.findAll().get(0);
        mockMvc.perform(post("/stream/" + t.getId() + "/reproducao").with(csrf()).param("segundos", "31"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.validada").value(true));
        mockMvc.perform(post("/stream/" + t.getId() + "/reproducao").with(csrf()).param("segundos", "5"))
                .andExpect(jsonPath("$.validada").value(false));
    }
}
