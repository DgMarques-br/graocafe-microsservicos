package br.com.graocafe.pedidos.domain;

/** O que o cliente pede: só o item e a quantidade. Preço nunca vem daqui. */
public record ItemSolicitado(String itemId, int quantidade) {
}
