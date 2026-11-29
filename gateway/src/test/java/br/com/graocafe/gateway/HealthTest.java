package br.com.graocafe.gateway;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "cors.allowed-origins=http://localhost:5173")
@AutoConfigureMockMvc
class HealthTest {

  @Autowired
  MockMvc mvc;

  @Test
  void healthUp() throws Exception {
    mvc.perform(get("/actuator/health"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("UP"));
  }

  @Test
  void corsLiberaFrontend() throws Exception {
    mvc.perform(options("/api/itens")
            .header(HttpHeaders.ORIGIN, "http://localhost:5173")
            .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
        .andExpect(status().isOk())
        .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:5173"))
        .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS, "true"));
  }

  @Test
  void sessaoHttpLocalUsaLax() throws Exception {
    mvc.perform(post("/api/sessao").contentType("application/json").content("{\"nome\":\"Ana\"}"))
        .andExpect(status().isCreated())
        .andExpect(header().string(HttpHeaders.SET_COOKIE, allOf(
            containsString("graocafe_session="), containsString("HttpOnly"),
            containsString("SameSite=Lax"), not(containsString("Secure")))));
  }

  @Test
  void sessaoHttpsUsaNoneSecureELeitura() throws Exception {
    String set = mvc.perform(post("/api/sessao").secure(true).contentType("application/json")
            .content("{\"nome\":\"Ana\"}"))
        .andExpect(status().isCreated())
        .andExpect(header().string(HttpHeaders.SET_COOKIE, allOf(
            containsString("SameSite=None"), containsString("Secure"))))
        .andReturn().getResponse().getHeader(HttpHeaders.SET_COOKIE);
    String token = set.substring(set.indexOf('=') + 1, set.indexOf(';'));
    mvc.perform(get("/api/sessao").cookie(new Cookie("graocafe_session", token)))
        .andExpect(status().isOk()).andExpect(jsonPath("$.nome").value("Ana"));
    mvc.perform(get("/api/sessao")).andExpect(status().isUnauthorized());
  }
}
