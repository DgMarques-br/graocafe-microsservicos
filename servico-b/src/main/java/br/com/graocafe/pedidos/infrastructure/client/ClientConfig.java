package br.com.graocafe.pedidos.infrastructure.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(ResilienciaProperties.class)
class ClientConfig {

  @Bean
  ServicoAClient servicoAClient(RestClient.Builder builder, ResilienciaProperties props,
      @Value("${servicos.servico-a-url}") String servicoAUrl) {
    RestClient http = builder.baseUrl(servicoAUrl).requestFactory(ChamadaResiliente.requestFactory(props)).build();
    return new ServicoAClient(http, new ChamadaResiliente("servico-a", props));
  }
}
