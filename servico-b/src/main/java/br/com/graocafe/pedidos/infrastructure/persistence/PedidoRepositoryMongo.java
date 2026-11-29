package br.com.graocafe.pedidos.infrastructure.persistence;

import br.com.graocafe.pedidos.domain.Pedido;
import br.com.graocafe.pedidos.domain.PedidoRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

/** Adaptador MongoDB da porta {@link PedidoRepository}. */
@Repository
class PedidoRepositoryMongo implements PedidoRepository {

  private final PedidoMongoRepository mongo;

  PedidoRepositoryMongo(PedidoMongoRepository mongo) {
    this.mongo = mongo;
  }

  @Override
  public List<Pedido> findAll() {
    return mongo.findAll().stream().map(PedidoDocument::paraDominio).toList();
  }

  @Override
  public Optional<Pedido> findById(String id) {
    return mongo.findById(id).map(PedidoDocument::paraDominio);
  }

  @Override
  public Pedido save(Pedido pedido) {
    return mongo.save(PedidoDocument.de(pedido)).paraDominio();
  }

  @Override
  public void deleteById(String id) {
    mongo.deleteById(id);
  }
}
