package br.com.graocafe.cardapio.infrastructure.persistence;

import br.com.graocafe.cardapio.domain.Item;
import br.com.graocafe.cardapio.domain.ItemRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

/** Adaptador MongoDB da porta {@link ItemRepository}. */
@Repository
class ItemRepositoryMongo implements ItemRepository {

  private final ItemMongoRepository mongo;

  ItemRepositoryMongo(ItemMongoRepository mongo) {
    this.mongo = mongo;
  }

  @Override
  public List<Item> findAll() {
    return mongo.findAll().stream().map(ItemDocument::paraDominio).toList();
  }

  @Override
  public Optional<Item> findById(String id) {
    return mongo.findById(id).map(ItemDocument::paraDominio);
  }

  @Override
  public boolean existsById(String id) {
    return mongo.existsById(id);
  }

  @Override
  public Item save(Item item) {
    return mongo.save(ItemDocument.de(item)).paraDominio();
  }

  @Override
  public void deleteById(String id) {
    mongo.deleteById(id);
  }
}
