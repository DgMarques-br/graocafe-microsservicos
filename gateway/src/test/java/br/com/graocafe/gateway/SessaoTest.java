package br.com.graocafe.gateway;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Ciclo de vida do cookie graocafe_session. O proxy é mock: nenhum microsserviço é chamado. */
@SpringBootTest(properties = {"cors.allowed-origins=http://localhost:5173", "sessao.senha=4321"})
@AutoConfigureMockMvc
class SessaoTest {

  private static final String ORIGEM = "http://localhost:5173";

  @Autowired
  MockMvc mvc;

  @MockitoBean
  GatewayProxy proxy;

  private static String token(MvcResult r) {
    String set = r.getResponse().getHeader(HttpHeaders.SET_COOKIE);
    return set.substring(set.indexOf('=') + 1, set.indexOf(';'));
  }

  private static Cookie cookie(String token) {
    return new Cookie(SessaoCookie.NOME, token);
  }

  private static MockHttpServletRequestBuilder login(String nome, String pin) {
    return post("/api/sessao/login").contentType("application/json")
        .content("{\"nome\":\"" + nome + "\",\"pin\":\"" + pin + "\"}");
  }

  private String visitante() throws Exception {
    return token(mvc.perform(get("/api/sessao")).andReturn());
  }

  private String atendente() throws Exception {
    return token(mvc.perform(login("Ana", "4321").cookie(cookie(visitante()))).andReturn());
  }

  @Test
  void primeiroAcessoEmiteCookieDeVisitante() throws Exception {
    mvc.perform(get("/api/sessao"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.tipo").value("VISITANTE"))
        .andExpect(jsonPath("$.autenticado").value(false))
        .andExpect(jsonPath("$.expiraEm").isNotEmpty())
        .andExpect(header().string(HttpHeaders.SET_COOKIE, allOf(
            containsString("graocafe_session="), containsString("HttpOnly"), containsString("Path=/"),
            containsString("Max-Age=1800"), containsString("SameSite=Lax"), not(containsString("Secure")))));
  }

  @Test
  void primeiroAcessoEmQualquerRotaDaApiTambemEmiteCookie() throws Exception {
    doReturn(ResponseEntity.ok("[]")).when(proxy).encaminhar(any(), any(), any(), any(), any(), any());

    mvc.perform(get("/api/itens"))
        .andExpect(status().isOk())
        .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("graocafe_session=")));
  }

  @Test
  void sessaoValidaNaoReemiteCookie() throws Exception {
    mvc.perform(get("/api/sessao").cookie(cookie(visitante())))
        .andExpect(status().isOk())
        .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE));
  }

  @Test
  void preflightEActuatorNaoCriamSessao() throws Exception {
    mvc.perform(options("/api/itens").header(HttpHeaders.ORIGIN, ORIGEM)
            .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
        .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE));
    mvc.perform(get("/actuator/health")).andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE));
  }

  @Test
  void loginRotacionaOToken() throws Exception {
    String antigo = visitante();

    MvcResult r = mvc.perform(login("  Ana  ", "4321").cookie(cookie(antigo)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.tipo").value("ATENDENTE"))
        .andExpect(jsonPath("$.autenticado").value(true))
        .andExpect(jsonPath("$.nome").value("Ana"))
        .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Max-Age=28800")))
        .andReturn();
    String novo = token(r);

    assertNotEquals(antigo, novo);
    mvc.perform(get("/api/sessao").cookie(cookie(novo)))
        .andExpect(jsonPath("$.autenticado").value(true)).andExpect(jsonPath("$.nome").value("Ana"));
    // O token anterior foi invalidado: quem o reapresentar recebe outro visitante.
    MvcResult velho = mvc.perform(get("/api/sessao").cookie(cookie(antigo)))
        .andExpect(jsonPath("$.autenticado").value(false)).andReturn();
    assertNotEquals(antigo, token(velho));
  }

  @Test
  void loginSemCookiePrevioTambemFunciona() throws Exception {
    mvc.perform(login("Ana", "4321"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.autenticado").value(true));
  }

  @Test
  void pinErradoDa401ESemRotacao() throws Exception {
    String visitante = visitante();
    mvc.perform(login("Ana", "0000").cookie(cookie(visitante)))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.erro").value("PIN do balcão inválido."))
        .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE));
    mvc.perform(get("/api/sessao").cookie(cookie(visitante)))
        .andExpect(jsonPath("$.autenticado").value(false))
        .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE));
  }

  @Test
  void pinPadraoNaoValeQuandoAtendenteSenhaEstaDefinida() throws Exception {
    mvc.perform(login("Ana", GatewayApplication.PIN_PADRAO)).andExpect(status().isUnauthorized());
  }

  @Test
  void loginValidaNome() throws Exception {
    mvc.perform(login("   ", "4321")).andExpect(status().isBadRequest());
    mvc.perform(login("A".repeat(61), "4321")).andExpect(status().isBadRequest());
    mvc.perform(post("/api/sessao/login").contentType("application/json").content("{\"nome\":\"Ana\"}"))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void logoutInvalidaEEmiteNovoVisitante() throws Exception {
    String atendente = atendente();

    MvcResult r = mvc.perform(post("/api/sessao/logout").cookie(cookie(atendente)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.tipo").value("VISITANTE"))
        .andExpect(jsonPath("$.autenticado").value(false))
        .andReturn();

    assertNotEquals(atendente, token(r));
    mvc.perform(get("/api/sessao").cookie(cookie(atendente))).andExpect(jsonPath("$.autenticado").value(false));
  }

  @Test
  void httpsUsaSameSiteNoneESecure() throws Exception {
    mvc.perform(login("Ana", "4321").secure(true))
        .andExpect(status().isOk())
        .andExpect(header().string(HttpHeaders.SET_COOKIE, allOf(
            containsString("HttpOnly"), containsString("SameSite=None"), containsString("Secure"))));
  }

  @Test
  void visitanteNaoEscreveE401SaiComCors() throws Exception {
    String visitante = visitante();
    mvc.perform(post("/api/itens").cookie(cookie(visitante)).header(HttpHeaders.ORIGIN, ORIGEM)
            .contentType("application/json").content("{}"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.title").value("Login necessário"))
        .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, ORIGEM))
        .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS, "true"));
    mvc.perform(put("/api/itens/1").cookie(cookie(visitante)).contentType("application/json").content("{}"))
        .andExpect(status().isUnauthorized());
    mvc.perform(delete("/api/pedidos/1").cookie(cookie(visitante))).andExpect(status().isUnauthorized());
    mvc.perform(post("/api/pedidos").contentType("application/json").content("{}"))
        .andExpect(status().isUnauthorized());

    verifyNoInteractions(proxy);
  }

  @Test
  void visitanteLeEAtendenteEscreve() throws Exception {
    doReturn(ResponseEntity.ok("[]")).when(proxy).encaminhar(any(), any(), any(), any(), any(), any());
    mvc.perform(get("/api/pedidos").cookie(cookie(visitante()))).andExpect(status().isOk());

    mvc.perform(post("/api/pedidos").cookie(cookie(atendente())).contentType("application/json").content("{}"))
        .andExpect(status().isOk());

    verify(proxy).encaminhar(eq("pedidos"), eq(HttpMethod.POST), eq("/pedidos"), any(), any(), any());
  }
}
