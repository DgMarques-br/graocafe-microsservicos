package br.com.graocafe.cardapio.infrastructure.persistence;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface ItemMongoRepository extends MongoRepository<ItemDocument, String> {
}
