package br.com.graocafe.gateway;

import java.time.Instant;

/** Sessão guardada no gateway. O token é o valor do cookie graocafe_session. */
public record Sessao(String token, Tipo tipo, String nome, Instant expiraEm) {

  public enum Tipo { VISITANTE, ATENDENTE }

  public boolean autenticada() {
    return tipo == Tipo.ATENDENTE;
  }
}
