package br.com.graocafe.pedidos.application;

import br.com.graocafe.pedidos.domain.CardapioPort;
import br.com.graocafe.pedidos.domain.ItemCardapio;
import br.com.graocafe.pedidos.domain.ItemIndisponivelException;
import br.com.graocafe.pedidos.domain.Pedido;
import br.com.graocafe.pedidos.domain.PedidoNaoEncontradoException;
import br.com.graocafe.pedidos.domain.PedidoRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;

/** Casos de uso de pedidos. Preço e disponibilidade vêm sempre do cardápio, nunca do cliente. */
@Service
public class PedidoService {

  private final PedidoRepository repositorio;
  private final CardapioPort cardapio;

  public PedidoService(PedidoRepository repositorio, CardapioPort cardapio) {
    this.repositorio = repositorio;
    this.cardapio = cardapio;
  }

  public List<Pedido> listar() {
    return repositorio.findAll();
  }

  public Pedido buscar(String id) {
    return repositorio.findById(id).orElseThrow(() -> new PedidoNaoEncontradoException(id));
  }

  public Pedido criar(String cliente, String itemId, int quantidade) {
    return repositorio.save(montar(null, Instant.now(), cliente, itemId, quantidade));
  }

  public Pedido atualizar(String id, String cliente, String itemId, int quantidade) {
    Pedido atual = buscar(id);
    return repositorio.save(montar(id, atual.criadoEm(), cliente, itemId, quantidade));
  }

  public void remover(String id) {
    buscar(id);
    repositorio.deleteById(id);
  }

  // Se o servico-a não confirmar o item, buscarItem lança exceção e nada é salvo.
  private Pedido montar(String id, Instant criadoEm, String cliente, String itemId, int quantidade) {
    ItemCardapio item = cardapio.buscarItem(itemId);
    if (!Boolean.TRUE.equals(item.disponivel())) {
      throw new ItemIndisponivelException(item.nome());
    }
    BigDecimal total = item.preco().multiply(BigDecimal.valueOf(quantidade));
    return new Pedido(id, cliente, item.id(), item.nome(), quantidade, item.preco(), total, criadoEm);
  }
}
