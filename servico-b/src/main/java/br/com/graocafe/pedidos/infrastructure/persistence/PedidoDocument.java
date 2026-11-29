package br.com.graocafe.pedidos.infrastructure.persistence;

import br.com.graocafe.pedidos.domain.Pedido;
import java.math.BigDecimal;
import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

/** Formato gravado na coleção "pedidos" (inalterado em relação à versão anterior). */
@Document("pedidos")
public record PedidoDocument(
    @Id String id,
    String cliente,
    String itemId,
    String nomeItem,
    int quantidade,
    @Field(targetType = FieldType.DECIMAL128) BigDecimal precoUnitario,
    @Field(targetType = FieldType.DECIMAL128) BigDecimal total,
    Instant criadoEm) {

  static PedidoDocument de(Pedido p) {
    return new PedidoDocument(p.id(), p.cliente(), p.itemId(), p.nomeItem(), p.quantidade(),
        p.precoUnitario(), p.total(), p.criadoEm());
  }

  Pedido paraDominio() {
    return new Pedido(id, cliente, itemId, nomeItem, quantidade, precoUnitario, total, criadoEm);
  }
}
