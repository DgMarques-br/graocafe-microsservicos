package br.com.graocafe.gateway;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.ExpectedCount.times;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class GatewayProxyTest {

  private static final ResilienciaProperties PROPS = new ResilienciaProperties(
      Duration.ofSeconds(1), Duration.ofSeconds(1), 3, Duration.ofMillis(10), 2.0, 10, 50f, Duration.ofMinutes(1));
  private static final String ITENS = "http://servico-a/itens";
  private static final String CARDAPIO = "[{\"id\":\"1\",\"nome\":\"Espresso\"}]";

  MockRestServiceServer servidor;
  GatewayProxy proxy;

  @BeforeEach
  void setUp() {
    criar(Duration.ofMinutes(10));
  }

  private void criar(Duration cacheTtl) {
    RestClient.Builder builder = RestClient.builder();
    servidor = MockRestServiceServer.bindTo(builder).build();
    proxy = new GatewayProxy(builder.build(), Map.of(
        "itens", new GatewayProxy.Destino("servico-a", "http://servico-a", new ChamadaResiliente("servico-a", PROPS)),
        "pedidos", new GatewayProxy.Destino("servico-b", "http://servico-b", new ChamadaResiliente("servico-b", PROPS))),
        cacheTtl);
  }

  private ResponseEntity<?> getItens() {
    return proxy.encaminhar("itens", HttpMethod.GET, "/itens", null, null, null);
  }

  private ResponseEntity<?> postPedido() {
    return proxy.encaminhar("pedidos", HttpMethod.POST, "/pedidos", null, MediaType.APPLICATION_JSON_VALUE,
        "{\"itemId\":\"1\"}".getBytes(StandardCharsets.UTF_8));
  }

  private static String corpo(ResponseEntity<?> resposta) {
    return new String((byte[]) resposta.getBody(), StandardCharsets.UTF_8);
  }

  @Test
  void repassaRespostaNormal() {
    servidor.expect(once(), requestTo(ITENS)).andRespond(withSuccess(CARDAPIO, MediaType.APPLICATION_JSON));

    ResponseEntity<?> resposta = getItens();

    assertEquals(HttpStatus.OK, resposta.getStatusCode());
    assertEquals(CARDAPIO, corpo(resposta));
    assertNull(resposta.getHeaders().getFirst("X-Fallback"));
    servidor.verify();
  }

  @Test
  void retryRecuperaApos502() {
    servidor.expect(once(), requestTo(ITENS)).andRespond(withStatus(HttpStatus.BAD_GATEWAY));
    servidor.expect(once(), requestTo(ITENS)).andRespond(withSuccess(CARDAPIO, MediaType.APPLICATION_JSON));

    assertEquals(HttpStatus.OK, getItens().getStatusCode());
    servidor.verify();
  }

  @Test
  void naoRepete404() {
    servidor.expect(once(), requestTo(ITENS + "/x")).andRespond(withStatus(HttpStatus.NOT_FOUND));

    ResponseEntity<?> resposta = proxy.encaminhar("itens", HttpMethod.GET, "/itens/x", null, null, null);

    assertEquals(HttpStatus.NOT_FOUND, resposta.getStatusCode());
    servidor.verify();
  }

  @Test
  void servicoAForaUsaCacheComAviso() {
    servidor.expect(once(), requestTo(ITENS)).andRespond(withSuccess(CARDAPIO, MediaType.APPLICATION_JSON));
    servidor.expect(times(3), requestTo(ITENS)).andRespond(withException(new SocketTimeoutException("Read timed out")));

    getItens();
    ResponseEntity<?> fallback = getItens();

    assertEquals(HttpStatus.OK, fallback.getStatusCode());
    assertEquals("cache", fallback.getHeaders().getFirst("X-Fallback"));
    assertEquals(CARDAPIO, corpo(fallback));
    servidor.verify();
  }

  @Test
  void servicoAForaSemCacheRetorna503() {
    servidor.expect(times(3), requestTo(ITENS)).andRespond(withException(new SocketTimeoutException("Read timed out")));

    ResponseEntity<?> resposta = getItens();

    assertEquals(HttpStatus.SERVICE_UNAVAILABLE, resposta.getStatusCode());
    assertInstanceOf(ProblemDetail.class, resposta.getBody());
    servidor.verify();
  }

  @Test
  void cacheExpiradoNaoEhUsado() {
    criar(Duration.ZERO);
    servidor.expect(once(), requestTo(ITENS)).andRespond(withSuccess(CARDAPIO, MediaType.APPLICATION_JSON));
    servidor.expect(times(3), requestTo(ITENS)).andRespond(withException(new SocketTimeoutException("Read timed out")));

    getItens();

    assertEquals(HttpStatus.SERVICE_UNAVAILABLE, getItens().getStatusCode());
  }

  @Test
  void postNaoRepeteParaNaoDuplicarPedido() {
    servidor.expect(once(), requestTo("http://servico-b/pedidos")).andExpect(method(HttpMethod.POST))
        .andRespond(withException(new SocketTimeoutException("Read timed out")));

    assertEquals(HttpStatus.SERVICE_UNAVAILABLE, postPedido().getStatusCode());
    servidor.verify();
  }

  @Test
  void repassa503ExplicativoDoServicoB() {
    String explicacao = "{\"detail\":\"Cardápio (servico-a) temporariamente indisponível\"}";
    servidor.expect(once(), requestTo("http://servico-b/pedidos"))
        .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE).contentType(MediaType.APPLICATION_PROBLEM_JSON).body(explicacao));

    ResponseEntity<?> resposta = postPedido();

    assertEquals(HttpStatus.SERVICE_UNAVAILABLE, resposta.getStatusCode());
    assertArrayEquals(explicacao.getBytes(StandardCharsets.UTF_8), (byte[]) resposta.getBody());
    servidor.verify();
  }
}
