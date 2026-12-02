package br.com.graocafe.pedidos.infrastructure.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import br.com.graocafe.pedidos.domain.ItemPedido;
import br.com.graocafe.pedidos.domain.Pedido;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class PedidoDocumentTest {

  private static final Instant AGORA = Instant.parse("2026-12-01T12:00:00Z");

  @Test
  void idaEVoltaComVariosItens() {
    Pedido pedido = new Pedido("p1", "Ana", List.of(
        new ItemPedido("1", "Espresso", 2, new BigDecimal("7.50"), new BigDecimal("15.00")),
        new ItemPedido("2", "Pão de queijo", 1, new BigDecimal("6.00"), new BigDecimal("6.00"))),
        new BigDecimal("21.00"), AGORA);

    PedidoDocument doc = PedidoDocument.de(pedido);

    assertNull(doc.itemId(), "pedido novo não grava os campos antigos");
    assertEquals(pedido, doc.paraDominio());
  }

  @Test
  void pedidoAntigoDeUmItemViraUmaLinha() {
    PedidoDocument antigo = new PedidoDocument("p0", "Bia", null, new BigDecimal("15.00"), AGORA,
        "1", "Espresso", 2, new BigDecimal("7.50"));

    Pedido pedido = antigo.paraDominio();

    assertEquals(List.of(new ItemPedido("1", "Espresso", 2, new BigDecimal("7.50"), new BigDecimal("15.00"))),
        pedido.itens());
    assertEquals(new BigDecimal("15.00"), pedido.total());
  }
}
