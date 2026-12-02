package br.com.graocafe.gateway;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class SessaoCookieTest {

  private final SessaoStoreTest.Relogio relogio = new SessaoStoreTest.Relogio();
  private final SessaoStore store =
      new SessaoStore(new SessaoProperties(Duration.ofMinutes(30), Duration.ofHours(8), 10, "1234"), relogio);

  private String emitir(Sessao sessao) {
    MockHttpServletResponse res = new MockHttpServletResponse();
    SessaoCookie.emitir(sessao, relogio, new MockHttpServletRequest(), res);
    return res.getHeader(HttpHeaders.SET_COOKIE);
  }

  @Test
  void maxAgeNaoPerdeUmSegundoPorFracaoDeTempo() {
    Sessao visitante = store.criarVisitante();
    Sessao atendente = store.criarAtendente("Ana");
    // Entre criar e emitir o relógio anda um pouco (no CI, microssegundos).
    relogio.agora = relogio.agora.plusMillis(1);

    assertThat(emitir(visitante), containsString("Max-Age=1800"));
    assertThat(emitir(atendente), containsString("Max-Age=28800"));
  }

  @Test
  void sessaoJaExpiradaSaiComMaxAgeZero() {
    Sessao visitante = store.criarVisitante();
    relogio.agora = relogio.agora.plus(Duration.ofHours(1));

    assertThat(emitir(visitante), containsString("Max-Age=0"));
  }
}
