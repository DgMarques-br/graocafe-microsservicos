package br.com.graocafe.cardapio.infrastructure.web;

import static org.springframework.http.HttpStatus.CREATED;
import static org.springframework.http.HttpStatus.NO_CONTENT;

import br.com.graocafe.cardapio.application.ItemService;
import br.com.graocafe.cardapio.domain.Item;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/itens")
public class ItemController {

  private final ItemService itens;

  public ItemController(ItemService itens) {
    this.itens = itens;
  }

  @GetMapping
  public List<Item> listar() {
    return itens.listar();
  }

  @GetMapping("/{id}")
  public Item buscar(@PathVariable String id) {
    return itens.buscar(id);
  }

  @PostMapping
  @ResponseStatus(CREATED)
  public Item criar(@Valid @RequestBody ItemRequest item) {
    return itens.criar(item.paraDominio());
  }

  @PutMapping("/{id}")
  public Item atualizar(@PathVariable String id, @Valid @RequestBody ItemRequest item) {
    return itens.atualizar(id, item.paraDominio());
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(NO_CONTENT)
  public void remover(@PathVariable String id) {
    itens.remover(id);
  }
}
