package br.com.graocafe.pedidos.infrastructure.client;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.core.IntervalFunction;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import java.net.http.HttpClient;
import java.util.function.Supplier;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;

/** Circuit Breaker + Retry (backoff exponencial) para um destino HTTP. */
public class ChamadaResiliente {

  private final CircuitBreaker circuitBreaker;
  private final Retry retry;

  public ChamadaResiliente(String destino, ResilienciaProperties props) {
    this.circuitBreaker = CircuitBreaker.of(destino, CircuitBreakerConfig.custom()
        .slidingWindowSize(props.cbJanela())
        .minimumNumberOfCalls(props.cbJanela())
        .failureRateThreshold(props.cbTaxaFalhas())
        .waitDurationInOpenState(props.cbTempoAberto())
        .recordException(e -> transitoria(e) || e instanceof HttpServerErrorException)
        .build());
    this.retry = Retry.of(destino, RetryConfig.custom()
        .maxAttempts(props.maxTentativas())
        .intervalFunction(IntervalFunction.ofExponentialBackoff(props.esperaInicial(), props.multiplicador()))
        .retryOnException(ChamadaResiliente::transitoria)
        .build());
  }

  /** Retry por fora do Circuit Breaker: cada tentativa conta no CB e, com o CB aberto, não há nova tentativa. */
  public <T> T executar(Supplier<T> chamada) {
    return Retry.decorateSupplier(retry, CircuitBreaker.decorateSupplier(circuitBreaker, chamada)).get();
  }

  public CircuitBreaker circuitBreaker() {
    return circuitBreaker;
  }

  /** Só timeout, falha de rede e HTTP 502/503/504. Nunca 4xx. */
  static boolean transitoria(Throwable e) {
    return e instanceof ResourceAccessException || e instanceof FalhaTransitoriaException;
  }

  public static ClientHttpRequestFactory requestFactory(ResilienciaProperties props) {
    HttpClient http = HttpClient.newBuilder()
        .connectTimeout(props.connectTimeout())
        .version(HttpClient.Version.HTTP_1_1)
        .build();
    JdkClientHttpRequestFactory fabrica = new JdkClientHttpRequestFactory(http);
    fabrica.setReadTimeout(props.readTimeout());
    return fabrica;
  }
}
