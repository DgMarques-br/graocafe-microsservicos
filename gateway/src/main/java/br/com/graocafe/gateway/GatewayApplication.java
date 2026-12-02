package br.com.graocafe.gateway;

import java.time.Clock;
import java.time.Duration;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.web.client.RestClient;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@SpringBootApplication
@EnableConfigurationProperties({ResilienciaProperties.class, SessaoProperties.class})
public class GatewayApplication implements WebMvcConfigurer {

  private static final Logger log = LoggerFactory.getLogger(GatewayApplication.class);
  /** Fallback só para execução local e testes; em produção ATENDENTE_SENHA deve estar definida. */
  static final String PIN_PADRAO = "1234";

  @Value("${cors.allowed-origins}")
  private String[] origensPermitidas;

  public static void main(String[] args) {
    SpringApplication.run(GatewayApplication.class, args);
  }

  @Bean
  GatewayProxy gatewayProxy(RestClient.Builder builder, ResilienciaProperties props,
      @Value("${servicos.servico-a-url}") String servicoAUrl,
      @Value("${servicos.servico-b-url}") String servicoBUrl,
      @Value("${gateway.cache-ttl}") Duration cacheTtl) {
    RestClient http = builder.requestFactory(ChamadaResiliente.requestFactory(props)).build();
    // Circuit Breaker separado por serviço de destino.
    return new GatewayProxy(http, Map.of(
        "itens", new GatewayProxy.Destino("servico-a", servicoAUrl, new ChamadaResiliente("servico-a", props)),
        "pedidos", new GatewayProxy.Destino("servico-b", servicoBUrl, new ChamadaResiliente("servico-b", props))),
        cacheTtl);
  }

  @Bean
  Clock relogio() {
    return Clock.systemUTC();
  }

  @Bean
  SessaoStore sessaoStore(SessaoProperties props, Clock relogio) {
    if (PIN_PADRAO.equals(props.senha())) {
      log.warn("ATENDENTE_SENHA não definida: usando o PIN padrão de desenvolvimento. Defina-a em produção.");
    }
    return new SessaoStore(props, relogio);
  }

  @Bean
  FilterRegistrationBean<SessaoFilter> sessaoFilter(SessaoStore store, Clock relogio) {
    FilterRegistrationBean<SessaoFilter> registro = new FilterRegistrationBean<>(new SessaoFilter(store, relogio));
    registro.addUrlPatterns("/api/*");
    return registro;
  }

  @Override
  public void addCorsMappings(CorsRegistry registry) {
    registry.addMapping("/api/**")
        .allowedOrigins(origensPermitidas)
        .allowedMethods("GET", "POST", "PUT", "DELETE")
        .allowCredentials(true)
        .exposedHeaders("X-Fallback", "X-Fallback-Cached-At");
  }
}
