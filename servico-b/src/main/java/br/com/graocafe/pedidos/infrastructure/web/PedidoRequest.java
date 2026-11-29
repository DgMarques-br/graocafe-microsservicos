package br.com.graocafe.pedidos.infrastructure.web;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Preço não vem do cliente: é sempre o confirmado pelo servico-a. */
public record PedidoRequest(
    @NotBlank @Size(max = 80) String cliente,
    @NotBlank String itemId,
    @Min(1) @Max(50) int quantidade) {
}
