package br.com.graocafe.pedidos.infrastructure.persistence;

import br.com.graocafe.pedidos.domain.ItemPedido;
import br.com.graocafe.pedidos.domain.Pedido;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

/**
 * Formato gravado na coleção "pedidos". Pedidos novos usam a lista {@code itens}; os campos
 * itemId/nomeItem/quantidade/precoUnitario existem só para ler pedidos antigos, de um item.
 */
@Document("pedidos")
public record PedidoDocument(
    @Id String id,
    String cliente,
    List<Linha> itens,
    @Field(targetType = FieldType.DECIMAL128) BigDecimal total,
    Instant criadoEm,
    String itemId,
    String nomeItem,
    Integer quantidade,
    @Field(targetType = FieldType.DECIMAL128) BigDecimal precoUnitario) {

  public record Linha(
      String itemId,
      String nomeItem,
      int quantidade,
      @Field(targetType = FieldType.DECIMAL128) BigDecimal precoUnitario,
      @Field(targetType = FieldType.DECIMAL128) BigDecimal subtotal) {
  }

  static PedidoDocument de(Pedido p) {
    List<Linha> linhas = p.itens().stream()
        .map(i -> new Linha(i.itemId(), i.nomeItem(), i.quantidade(), i.precoUnitario(), i.subtotal()))
        .toList();
    return new PedidoDocument(p.id(), p.cliente(), linhas, p.total(), p.criadoEm(), null, null, null, null);
  }

  Pedido paraDominio() {
    List<ItemPedido> linhas;
    if (itens != null && !itens.isEmpty()) {
      linhas = itens.stream()
          .map(l -> new ItemPedido(l.itemId(), l.nomeItem(), l.quantidade(), l.precoUnitario(), l.subtotal()))
          .toList();
    } else if (itemId != null) {
      // Pedido antigo (um item só): o total gravado é o subtotal dessa única linha.
      linhas = List.of(new ItemPedido(itemId, nomeItem, quantidade == null ? 0 : quantidade, precoUnitario, total));
    } else {
      linhas = List.of();
    }
    return new Pedido(id, cliente, linhas, total, criadoEm);
  }
}
