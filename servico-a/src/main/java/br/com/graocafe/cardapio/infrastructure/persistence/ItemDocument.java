package br.com.graocafe.cardapio.infrastructure.persistence;

import br.com.graocafe.cardapio.domain.Item;
import java.math.BigDecimal;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

/** Formato gravado na coleção "cardapio" (inalterado em relação à versão anterior). */
@Document("cardapio")
public record ItemDocument(
    @Id String id,
    String nome,
    String descricao,
    Item.Categoria categoria,
    @Field(targetType = FieldType.DECIMAL128) BigDecimal preco,
    Boolean disponivel) {

  static ItemDocument de(Item i) {
    return new ItemDocument(i.id(), i.nome(), i.descricao(), i.categoria(), i.preco(), i.disponivel());
  }

  Item paraDominio() {
    return new Item(id, nome, descricao, categoria, preco, disponivel);
  }
}
