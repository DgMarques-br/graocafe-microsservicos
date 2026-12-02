package br.com.graocafe.gateway;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Sessões em memória com validade fixa e teto de quantidade.
 * Somem ao reiniciar o gateway; usar Redis/Spring Session se virar autenticação real.
 */
public class SessaoStore {

  private final Map<String, Sessao> sessoes = new ConcurrentHashMap<>();
  private final SessaoProperties props;
  private final Clock relogio;

  public SessaoStore(SessaoProperties props, Clock relogio) {
    this.props = props;
    this.relogio = relogio;
  }

  public Sessao criarVisitante() {
    return guardar(Sessao.Tipo.VISITANTE, null, props.ttlVisitante());
  }

  public Sessao criarAtendente(String nome) {
    return guardar(Sessao.Tipo.ATENDENTE, nome, props.ttlAtendente());
  }

  /** Sessão válida do token; uma expirada é apagada e tratada como inexistente. */
  public Optional<Sessao> buscar(String token) {
    if (token == null || token.isEmpty()) {
      return Optional.empty();
    }
    Sessao sessao = sessoes.get(token);
    if (sessao != null && !sessao.expiraEm().isAfter(relogio.instant())) {
      sessoes.remove(token, sessao);
      return Optional.empty();
    }
    return Optional.ofNullable(sessao);
  }

  public void remover(String token) {
    if (token != null) {
      sessoes.remove(token);
    }
  }

  public int tamanho() {
    return sessoes.size();
  }

  private Sessao guardar(Sessao.Tipo tipo, String nome, Duration ttl) {
    if (sessoes.size() >= props.maxSessoes()) {
      liberarEspaco();
    }
    Sessao sessao = new Sessao(UUID.randomUUID().toString(), tipo, nome, relogio.instant().plus(ttl));
    sessoes.put(sessao.token(), sessao);
    return sessao;
  }

  /** Remove as expiradas; se ainda estiver cheio, as que expiram primeiro. */
  private synchronized void liberarEspaco() {
    Instant agora = relogio.instant();
    sessoes.values().removeIf(s -> !s.expiraEm().isAfter(agora));
    int excesso = sessoes.size() - props.maxSessoes() + 1;
    if (excesso > 0) {
      sessoes.values().stream()
          .sorted(Comparator.comparing(Sessao::expiraEm))
          .limit(excesso)
          .toList()
          .forEach(s -> sessoes.remove(s.token(), s));
    }
  }
}
