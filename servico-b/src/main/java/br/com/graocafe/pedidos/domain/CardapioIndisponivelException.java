package br.com.graocafe.pedidos.domain;

public class CardapioIndisponivelException extends RuntimeException {

  public CardapioIndisponivelException() {
    super("Cardápio (servico-a) temporariamente indisponível. O pedido não foi registrado; tente novamente em instantes.");
  }
}
