package br.com.graocafe.cardapio.domain;

import java.util.List;
import java.util.Optional;

/** Porta de saída: persistência de itens. */
public interface ItemRepository {

  List<Item> findAll();

  Optional<Item> findById(String id);

  boolean existsById(String id);

  Item save(Item item);

  void deleteById(String id);
}
