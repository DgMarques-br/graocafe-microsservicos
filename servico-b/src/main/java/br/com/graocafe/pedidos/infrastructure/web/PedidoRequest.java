package br.com.graocafe.pedidos.infrastructure.web;

import br.com.graocafe.pedidos.domain.ItemSolicitado;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Corpo de POST/PUT /pedidos. Preço não vem do cliente: é sempre o confirmado pelo servico-a. */
public record PedidoRequest(
    @NotBlank @Size(max = 80) String cliente,
    @NotEmpty @Size(max = 20) List<@Valid @NotNull Linha> itens) {

  public record Linha(@NotBlank String itemId, @Min(1) @Max(50) int quantidade) {
  }

  List<ItemSolicitado> paraDominio() {
    return itens.stream().map(l -> new ItemSolicitado(l.itemId(), l.quantidade())).toList();
  }
}
