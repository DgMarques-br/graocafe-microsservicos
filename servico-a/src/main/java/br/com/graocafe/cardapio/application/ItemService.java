package br.com.graocafe.cardapio.application;

import br.com.graocafe.cardapio.domain.Item;
import br.com.graocafe.cardapio.domain.ItemNaoEncontradoException;
import br.com.graocafe.cardapio.domain.ItemRepository;
import java.util.List;
import org.springframework.stereotype.Service;

/** Casos de uso do cardápio. */
@Service
public class ItemService {

  private final ItemRepository repositorio;

  public ItemService(ItemRepository repositorio) {
    this.repositorio = repositorio;
  }

  public List<Item> listar() {
    return repositorio.findAll();
  }

  public Item buscar(String id) {
    return repositorio.findById(id).orElseThrow(() -> new ItemNaoEncontradoException(id));
  }

  public Item criar(Item item) {
    return repositorio.save(item.withId(null));
  }

  public Item atualizar(String id, Item item) {
    exigir(id);
    return repositorio.save(item.withId(id));
  }

  public void remover(String id) {
    exigir(id);
    repositorio.deleteById(id);
  }

  private void exigir(String id) {
    if (!repositorio.existsById(id)) {
      throw new ItemNaoEncontradoException(id);
    }
  }
}
