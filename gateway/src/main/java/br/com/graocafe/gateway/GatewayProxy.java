package br.com.graocafe.gateway;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

/** Encaminha /api/{recurso}/** ao microsserviço dono do recurso, com resiliência e fallback seguro. */
public class GatewayProxy {

  private static final Logger log = LoggerFactory.getLogger(GatewayProxy.class);
  private static final Set<Integer> TRANSITORIOS = Set.of(502, 503, 504);
  // Teto de URLs em cache, para query strings arbitrárias não esgotarem o heap de 256MB.
  private static final int CACHE_MAX = 500;

  public record Destino(String nome, String baseUrl, ChamadaResiliente resiliencia) {
  }

  private record Copia(ResponseEntity<byte[]> resposta, Instant em) {
  }

  private final RestClient http;
  private final Map<String, Destino> destinos;
  private final Duration cacheTtl;
  private final Map<String, Copia> cache = new ConcurrentHashMap<>();

  public GatewayProxy(RestClient http, Map<String, Destino> destinos, Duration cacheTtl) {
    this.http = http;
    this.destinos = destinos;
    this.cacheTtl = cacheTtl;
  }

  /** caminho: parte após /api, ex. "/itens/1". */
  public ResponseEntity<?> encaminhar(String recurso, HttpMethod metodo, String caminho, String query,
      String contentType, byte[] corpo) {
    Destino destino = destinos.get(recurso);
    if (destino == null) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Rota desconhecida: /api/" + recurso);
    }
    URI uri = URI.create(destino.baseUrl() + caminho + (query == null ? "" : "?" + query));
    String chave = uri.toString();
    try {
      // POST não é idempotente: repetir após timeout poderia duplicar o pedido.
      ResponseEntity<byte[]> resposta = destino.resiliencia()
          .executar(() -> enviar(metodo, uri, contentType, corpo), metodo != HttpMethod.POST);
      if (metodo == HttpMethod.GET && resposta.getStatusCode().is2xxSuccessful()
          && (cache.size() < CACHE_MAX || cache.containsKey(chave))) {
        cache.put(chave, new Copia(resposta, Instant.now()));
      }
      return resposta;
    } catch (RestClientException | FalhaTransitoriaException | CallNotPermittedException e) {
      log.warn("Falha ao chamar {} ({} {}): {}", destino.nome(), metodo, uri, e.toString());
      return fallback(destino, metodo, chave, e);
    }
  }

  private ResponseEntity<byte[]> enviar(HttpMethod metodo, URI uri, String contentType, byte[] corpo) {
    RestClient.RequestBodySpec requisicao = http.method(metodo).uri(uri);
    if (contentType != null) {
      requisicao.header(HttpHeaders.CONTENT_TYPE, contentType);
    }
    if (corpo != null && corpo.length > 0) {
      requisicao.body(corpo);
    }
    ResponseEntity<byte[]> resposta = requisicao.exchange((req, res) -> {
      HttpHeaders cabecalhos = new HttpHeaders();
      if (res.getHeaders().getContentType() != null) {
        cabecalhos.setContentType(res.getHeaders().getContentType());
      }
      return new ResponseEntity<>(res.getBody().readAllBytes(), cabecalhos, res.getStatusCode());
    });
    if (TRANSITORIOS.contains(resposta.getStatusCode().value())) {
      throw new FalhaTransitoriaException(resposta);
    }
    return resposta;
  }

  private ResponseEntity<?> fallback(Destino destino, HttpMethod metodo, String chave, RuntimeException erro) {
    Copia copia = metodo == HttpMethod.GET ? cache.get(chave) : null;
    if (copia != null && copia.em().plus(cacheTtl).isAfter(Instant.now())) {
      return ResponseEntity.ok()
          .headers(copia.resposta().getHeaders())
          .header("X-Fallback", "cache")
          .header("X-Fallback-Cached-At", copia.em().toString())
          .body(copia.resposta().getBody());
    }
    // O microsserviço respondeu 502/503/504 com explicação própria (ex.: servico-b sem servico-a): repassa.
    if (erro instanceof FalhaTransitoriaException falha) {
      return falha.resposta();
    }
    ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
        destino.nome() + " temporariamente indisponível. Tente novamente em instantes.");
    problema.setTitle("Serviço indisponível");
    return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(problema);
  }
}
