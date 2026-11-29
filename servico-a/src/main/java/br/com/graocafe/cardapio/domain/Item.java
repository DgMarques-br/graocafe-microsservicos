package br.com.graocafe.cardapio.domain;

import java.math.BigDecimal;

/** Item do cardápio (regras de formato ficam na borda web; o domínio não conhece framework). */
public record Item(
    String id,
    String nome,
    String descricao,
    Categoria categoria,
    BigDecimal preco,
    Boolean disponivel) {

  public enum Categoria { BEBIDA, COMIDA }

  public Item withId(String id) {
    return new Item(id, nome, descricao, categoria, preco, disponivel);
  }
}
