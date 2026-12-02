package br.com.graocafe.pedidos.application;

import br.com.graocafe.pedidos.domain.CardapioPort;
import br.com.graocafe.pedidos.domain.ItemCardapio;
import br.com.graocafe.pedidos.domain.ItemIndisponivelException;
import br.com.graocafe.pedidos.domain.ItemPedido;
import br.com.graocafe.pedidos.domain.ItemSolicitado;
import br.com.graocafe.pedidos.domain.Pedido;
import br.com.graocafe.pedidos.domain.PedidoNaoEncontradoException;
import br.com.graocafe.pedidos.domain.PedidoRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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

  public Pedido criar(String cliente, List<ItemSolicitado> itens) {
    return repositorio.save(montar(null, Instant.now(), cliente, itens));
  }

  public Pedido atualizar(String id, String cliente, List<ItemSolicitado> itens) {
    Pedido atual = buscar(id);
    return repositorio.save(montar(id, atual.criadoEm(), cliente, itens));
  }

  public void remover(String id) {
    buscar(id);
    repositorio.deleteById(id);
  }

  // Todos os itens são confirmados antes de salvar: se o servico-a recusar ou não responder
  // qualquer um deles, a exceção sobe e nada é gravado.
  private Pedido montar(String id, Instant criadoEm, String cliente, List<ItemSolicitado> itens) {
    List<ItemPedido> linhas = new ArrayList<>();
    BigDecimal total = BigDecimal.ZERO;
    for (Map.Entry<String, Integer> pedido : agrupar(itens).entrySet()) {
      ItemCardapio item = cardapio.buscarItem(pedido.getKey());
      if (!Boolean.TRUE.equals(item.disponivel())) {
        throw new ItemIndisponivelException(item.nome());
      }
      BigDecimal subtotal = item.preco().multiply(BigDecimal.valueOf(pedido.getValue()));
      linhas.add(new ItemPedido(item.id(), item.nome(), pedido.getValue(), item.preco(), subtotal));
      total = total.add(subtotal);
    }
    return new Pedido(id, cliente, linhas, total, criadoEm);
  }

  /** O mesmo item repetido vira uma linha só, somando as quantidades (ordem preservada). */
  private static Map<String, Integer> agrupar(List<ItemSolicitado> itens) {
    Map<String, Integer> porItem = new LinkedHashMap<>();
    itens.forEach(i -> porItem.merge(i.itemId(), i.quantidade(), Integer::sum));
    return porItem;
  }
}
