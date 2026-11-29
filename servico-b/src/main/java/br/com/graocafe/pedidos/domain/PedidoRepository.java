package br.com.graocafe.pedidos.domain;

import java.util.List;
import java.util.Optional;

/** Porta de saída: persistência de pedidos. */
public interface PedidoRepository {

  List<Pedido> findAll();

  Optional<Pedido> findById(String id);

  Pedido save(Pedido pedido);

  void deleteById(String id);
}
