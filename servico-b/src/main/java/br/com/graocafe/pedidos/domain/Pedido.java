package br.com.graocafe.pedidos.domain;

import java.math.BigDecimal;
import java.time.Instant;

public record Pedido(
    String id,
    String cliente,
    String itemId,
    String nomeItem,
    int quantidade,
    BigDecimal precoUnitario,
    BigDecimal total,
    Instant criadoEm) {

  public Pedido withId(String id) {
    return new Pedido(id, cliente, itemId, nomeItem, quantidade, precoUnitario, total, criadoEm);
  }
}
