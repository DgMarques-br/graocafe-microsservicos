package br.com.graocafe.pedidos.domain;

public class ItemInexistenteException extends RuntimeException {

  public ItemInexistenteException(String id) {
    super("Item " + id + " não existe no cardápio");
  }
}
