package br.com.graocafe.cardapio.infrastructure.web;

import br.com.graocafe.cardapio.domain.Item;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** Corpo de POST/PUT /itens. O id nunca vem do cliente. */
public record ItemRequest(
    @NotBlank @Size(max = 80) String nome,
    @Size(max = 300) String descricao,
    @NotNull Item.Categoria categoria,
    @NotNull @DecimalMin("0.01") BigDecimal preco,
    @NotNull Boolean disponivel) {

  Item paraDominio() {
    return new Item(null, nome, descricao, categoria, preco, disponivel);
  }
}
