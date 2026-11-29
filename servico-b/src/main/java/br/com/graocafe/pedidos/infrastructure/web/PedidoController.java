package br.com.graocafe.pedidos.infrastructure.web;

import static org.springframework.http.HttpStatus.CREATED;
import static org.springframework.http.HttpStatus.NO_CONTENT;

import br.com.graocafe.pedidos.application.PedidoService;
import br.com.graocafe.pedidos.domain.Pedido;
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
@RequestMapping("/pedidos")
public class PedidoController {

  private final PedidoService pedidos;

  public PedidoController(PedidoService pedidos) {
    this.pedidos = pedidos;
  }

  @GetMapping
  public List<Pedido> listar() {
    return pedidos.listar();
  }

  @GetMapping("/{id}")
  public Pedido buscar(@PathVariable String id) {
    return pedidos.buscar(id);
  }

  @PostMapping
  @ResponseStatus(CREATED)
  public Pedido criar(@Valid @RequestBody PedidoRequest p) {
    return pedidos.criar(p.cliente(), p.itemId(), p.quantidade());
  }

  @PutMapping("/{id}")
  public Pedido atualizar(@PathVariable String id, @Valid @RequestBody PedidoRequest p) {
    return pedidos.atualizar(id, p.cliente(), p.itemId(), p.quantidade());
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(NO_CONTENT)
  public void remover(@PathVariable String id) {
    pedidos.remover(id);
  }
}
