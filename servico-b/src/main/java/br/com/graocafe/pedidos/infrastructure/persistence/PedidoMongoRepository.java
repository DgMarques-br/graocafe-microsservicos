package br.com.graocafe.pedidos.infrastructure.persistence;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface PedidoMongoRepository extends MongoRepository<PedidoDocument, String> {
}
