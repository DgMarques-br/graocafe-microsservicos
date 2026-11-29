package br.com.graocafe.pedidos.domain;

public class PedidoNaoEncontradoException extends RuntimeException {

  public PedidoNaoEncontradoException(String id) {
    super("Pedido " + id + " não encontrado");
  }
}
