package br.com.graocafe.pedidos.infrastructure.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.ExpectedCount.times;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServiceUnavailable;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import br.com.graocafe.pedidos.domain.CardapioIndisponivelException;
import br.com.graocafe.pedidos.domain.ItemCardapio;
import br.com.graocafe.pedidos.domain.ItemInexistenteException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import java.math.BigDecimal;
import java.net.SocketTimeoutException;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class ServicoAClientTest {

  // Janela do CB = 4 chamadas; espera de retry curta para o teste ser rápido.
  private static final ResilienciaProperties PROPS = new ResilienciaProperties(
      Duration.ofSeconds(1), Duration.ofSeconds(1), 3, Duration.ofMillis(10), 2.0, 4, 50f, Duration.ofMinutes(1));
  private static final String URL = "http://servico-a/itens/1";
  private static final String ESPRESSO = """
      {"id":"1","nome":"Espresso","preco":7.50,"disponivel":true,"categoria":"BEBIDA"}""";

  MockRestServiceServer servidor;
  ChamadaResiliente resiliencia;
  ServicoAClient client;

  @BeforeEach
  void setUp() {
    RestClient.Builder builder = RestClient.builder().baseUrl("http://servico-a");
    servidor = MockRestServiceServer.bindTo(builder).build();
    resiliencia = new ChamadaResiliente("servico-a", PROPS);
    client = new ServicoAClient(builder.build(), resiliencia);
  }

  @Test
  void fluxoNormal() {
    servidor.expect(once(), requestTo(URL)).andRespond(withSuccess(ESPRESSO, MediaType.APPLICATION_JSON));

    ItemCardapio item = client.buscarItem("1");

    assertEquals(new BigDecimal("7.50"), item.preco());
    servidor.verify();
  }

  @Test
  void retryRecuperaApos503() {
    servidor.expect(once(), requestTo(URL)).andRespond(withServiceUnavailable());
    servidor.expect(once(), requestTo(URL)).andRespond(withSuccess(ESPRESSO, MediaType.APPLICATION_JSON));

    assertEquals("Espresso", client.buscarItem("1").nome());
    servidor.verify();
  }

  @Test
  void timeoutEsgotaTentativasEAcionaFallback503() {
    servidor.expect(times(3), requestTo(URL)).andRespond(withException(new SocketTimeoutException("Read timed out")));

    assertThrows(CardapioIndisponivelException.class, () -> client.buscarItem("1"));

    servidor.verify();
  }

  @Test
  void naoRepete404() {
    servidor.expect(once(), requestTo(URL)).andRespond(withStatus(HttpStatus.NOT_FOUND));

    assertThrows(ItemInexistenteException.class, () -> client.buscarItem("1"));

    servidor.verify();
  }

  @Test
  void circuitBreakerAbreEParaDeChamarServicoA() {
    // 1a busca: 3 falhas; 2a busca: 4a falha atinge a janela e abre o CB, sem novas tentativas.
    servidor.expect(times(4), requestTo(URL)).andRespond(withException(new SocketTimeoutException("Read timed out")));

    assertThrows(CardapioIndisponivelException.class, () -> client.buscarItem("1"));
    assertThrows(CardapioIndisponivelException.class, () -> client.buscarItem("1"));
    assertEquals(CircuitBreaker.State.OPEN, resiliencia.circuitBreaker().getState());

    assertThrows(CardapioIndisponivelException.class, () -> client.buscarItem("1"));
    servidor.verify();
  }
}
