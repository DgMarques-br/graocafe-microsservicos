package br.com.graocafe.cardapio.domain;

public class ItemNaoEncontradoException extends RuntimeException {

  public ItemNaoEncontradoException(String id) {
    super("Item " + id + " não encontrado no cardápio");
  }
}
