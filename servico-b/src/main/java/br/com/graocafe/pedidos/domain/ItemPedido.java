package br.com.graocafe.pedidos.domain;

import java.math.BigDecimal;

/** Linha do pedido: nome e preço como o servico-a confirmou no momento do pedido. */
public record ItemPedido(
    String itemId,
    String nomeItem,
    int quantidade,
    BigDecimal precoUnitario,
    BigDecimal subtotal) {
}
