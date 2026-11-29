package br.com.graocafe.gateway;

import java.time.Duration;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.web.client.RestClient;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@SpringBootApplication
@EnableConfigurationProperties(ResilienciaProperties.class)
public class GatewayApplication implements WebMvcConfigurer {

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

  @Override
  public void addCorsMappings(CorsRegistry registry) {
    registry.addMapping("/api/**")
        .allowedOrigins(origensPermitidas)
        .allowedMethods("GET", "POST", "PUT", "DELETE")
        .allowCredentials(true)
        .exposedHeaders("X-Fallback", "X-Fallback-Cached-At");
  }
}
