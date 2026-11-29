package br.com.graocafe.pedidos.domain;

public class ItemIndisponivelException extends RuntimeException {

  public ItemIndisponivelException(String nome) {
    super("Item " + nome + " está indisponível no momento");
  }
}
