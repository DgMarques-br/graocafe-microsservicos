package br.com.graocafe.gateway;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Ciclo de vida do cookie graocafe_session.
 *
 * @param ttlVisitante validade da sessão emitida no primeiro acesso
 * @param ttlAtendente validade da sessão após o login
 * @param maxSessoes   teto de sessões em memória (heap de 256MB)
 * @param senha        PIN compartilhado do balcão (ATENDENTE_SENHA)
 */
@ConfigurationProperties("sessao")
public record SessaoProperties(Duration ttlVisitante, Duration ttlAtendente, int maxSessoes, String senha) {
}
