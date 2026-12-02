package br.com.graocafe.pedidos.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Pedido com um ou mais itens do cardápio. Total = soma dos subtotais confirmados no servico-a. */
public record Pedido(
    String id,
    String cliente,
    List<ItemPedido> itens,
    BigDecimal total,
    Instant criadoEm) {

  public Pedido {
    itens = List.copyOf(itens);
  }

  public Pedido withId(String id) {
    return new Pedido(id, cliente, itens, total, criadoEm);
  }
}
