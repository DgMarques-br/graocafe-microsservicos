package br.com.graocafe.pedidos.infrastructure.client;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("resiliencia")
public record ResilienciaProperties(
    Duration connectTimeout,
    Duration readTimeout,
    int maxTentativas,
    Duration esperaInicial,
    double multiplicador,
    int cbJanela,
    float cbTaxaFalhas,
    Duration cbTempoAberto) {
}
