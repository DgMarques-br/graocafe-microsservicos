package br.com.graocafe.gateway;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class SessaoStoreTest {

  /** Relógio que o teste avança à mão. */
  static class Relogio extends Clock {
    Instant agora = Instant.parse("2026-01-01T10:00:00Z");

    @Override
    public ZoneId getZone() {
      return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(ZoneId zone) {
      return this;
    }

    @Override
    public Instant instant() {
      return agora;
    }
  }

  private final Relogio relogio = new Relogio();

  private SessaoStore store(int max) {
    return new SessaoStore(new SessaoProperties(Duration.ofMinutes(30), Duration.ofHours(8), max, "1234"), relogio);
  }

  @Test
  void visitanteEAtendenteTemValidadesProprias() {
    SessaoStore store = store(10);
    Sessao visitante = store.criarVisitante();
    Sessao atendente = store.criarAtendente("Ana");

    assertEquals(Sessao.Tipo.VISITANTE, visitante.tipo());
    assertFalse(visitante.autenticada());
    assertEquals(relogio.agora.plus(Duration.ofMinutes(30)), visitante.expiraEm());
    assertTrue(atendente.autenticada());
    assertEquals("Ana", atendente.nome());
    assertEquals(relogio.agora.plus(Duration.ofHours(8)), atendente.expiraEm());
    assertNotEquals(visitante.token(), atendente.token());
  }

  @Test
  void sessaoExpiradaDeixaDeExistir() {
    SessaoStore store = store(10);
    Sessao visitante = store.criarVisitante();

    relogio.agora = relogio.agora.plus(Duration.ofMinutes(29));
    assertTrue(store.buscar(visitante.token()).isPresent());

    relogio.agora = relogio.agora.plus(Duration.ofMinutes(1));
    assertTrue(store.buscar(visitante.token()).isEmpty());
    assertEquals(0, store.tamanho());
  }

  @Test
  void tokenDesconhecidoOuVazioNaoTemSessao() {
    SessaoStore store = store(10);
    assertTrue(store.buscar(null).isEmpty());
    assertTrue(store.buscar("").isEmpty());
    assertTrue(store.buscar("inventado").isEmpty());
  }

  @Test
  void limiteDescartaExpiradasEDepoisAsMaisAntigas() {
    SessaoStore store = store(3);
    Sessao primeira = store.criarVisitante();
    relogio.agora = relogio.agora.plusSeconds(1);
    Sessao atendente = store.criarAtendente("Ana");
    relogio.agora = relogio.agora.plusSeconds(1);
    Sessao terceira = store.criarVisitante();

    Sessao quarta = store.criarVisitante();

    assertEquals(3, store.tamanho());
    assertTrue(store.buscar(primeira.token()).isEmpty(), "a que expira primeiro sai");
    assertTrue(store.buscar(atendente.token()).isPresent());
    assertTrue(store.buscar(terceira.token()).isPresent());
    assertTrue(store.buscar(quarta.token()).isPresent());
  }

  @Test
  void removerApagaASessao() {
    SessaoStore store = store(10);
    Sessao s = store.criarAtendente("Ana");
    store.remover(s.token());
    store.remover(null);
    assertTrue(store.buscar(s.token()).isEmpty());
  }
}
