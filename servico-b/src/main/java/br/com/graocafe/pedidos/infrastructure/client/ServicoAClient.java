package br.com.graocafe.pedidos.infrastructure.client;

import br.com.graocafe.pedidos.domain.CardapioIndisponivelException;
import br.com.graocafe.pedidos.domain.CardapioPort;
import br.com.graocafe.pedidos.domain.ItemCardapio;
import br.com.graocafe.pedidos.domain.ItemInexistenteException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Adaptador HTTP (Resilience4j) da porta {@link CardapioPort}. */
public class ServicoAClient implements CardapioPort {

  private static final Logger log = LoggerFactory.getLogger(ServicoAClient.class);
  private static final Set<Integer> TRANSITORIOS = Set.of(502, 503, 504);

  private final RestClient http;
  private final ChamadaResiliente resiliencia;

  public ServicoAClient(RestClient http, ChamadaResiliente resiliencia) {
    this.http = http;
    this.resiliencia = resiliencia;
  }

  /**
   * Confirma o item no cardápio. Sem confirmação do servico-a lança erro, então o pedido nunca é criado.
   * Fallback: indisponibilidade controlada (cache não serve como confirmação de item/preço).
   */
  @Override
  public ItemCardapio buscarItem(String id) {
    try {
      return resiliencia.executar(() -> http.get().uri("/itens/{id}", id).retrieve()
          .onStatus(s -> TRANSITORIOS.contains(s.value()), (req, res) -> {
            throw new FalhaTransitoriaException(res.getStatusCode().value());
          })
          .body(ItemCardapio.class));
    } catch (HttpClientErrorException.NotFound e) {
      throw new ItemInexistenteException(id);
    } catch (RestClientException | FalhaTransitoriaException | CallNotPermittedException e) {
      log.warn("servico-a indisponível ao buscar item {}: {}", id, e.toString());
      throw new CardapioIndisponivelException();
    }
  }
}
