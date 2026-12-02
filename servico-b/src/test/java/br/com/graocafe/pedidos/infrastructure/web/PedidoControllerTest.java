package br.com.graocafe.pedidos.infrastructure.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.graocafe.pedidos.application.PedidoService;
import br.com.graocafe.pedidos.domain.CardapioIndisponivelException;
import br.com.graocafe.pedidos.domain.CardapioPort;
import br.com.graocafe.pedidos.domain.ItemCardapio;
import br.com.graocafe.pedidos.domain.ItemInexistenteException;
import br.com.graocafe.pedidos.domain.Pedido;
import br.com.graocafe.pedidos.domain.PedidoRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@WebMvcTest(PedidoController.class)
@Import(PedidoService.class)
class PedidoControllerTest {

  private static final ItemCardapio ESPRESSO = new ItemCardapio("1", "Espresso", new BigDecimal("7.50"), true);
  private static final ItemCardapio PAO = new ItemCardapio("2", "Pão de queijo", new BigDecimal("6.00"), true);

  @Autowired
  MockMvc mvc;

  @MockitoBean
  PedidoRepository repositorio;

  @MockitoBean
  CardapioPort cardapio;

  @BeforeEach
  void salvarDevolveComId() {
    when(repositorio.save(any())).thenAnswer(inv -> ((Pedido) inv.getArgument(0)).withId("p1"));
  }

  private ResultActions criarPedido(String itensJson) throws Exception {
    return mvc.perform(post("/pedidos").contentType(MediaType.APPLICATION_JSON)
        .content("{\"cliente\":\"Ana\",\"itens\":" + itensJson + "}"));
  }

  private static String linha(String itemId, int quantidade) {
    return "{\"itemId\":\"" + itemId + "\",\"quantidade\":" + quantidade + "}";
  }

  @Test
  void criaPedidoComPrecoConfirmadoPeloCardapio() throws Exception {
    when(cardapio.buscarItem("1")).thenReturn(ESPRESSO);

    criarPedido("[" + linha("1", 2) + "]")
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value("p1"))
        .andExpect(jsonPath("$.itens[0].nomeItem").value("Espresso"))
        .andExpect(jsonPath("$.itens[0].precoUnitario").value(7.5))
        .andExpect(jsonPath("$.itens[0].subtotal").value(15.0))
        .andExpect(jsonPath("$.total").value(15.0));
  }

  @Test
  void criaPedidoComVariosItensESomaOTotal() throws Exception {
    when(cardapio.buscarItem("1")).thenReturn(ESPRESSO);
    when(cardapio.buscarItem("2")).thenReturn(PAO);

    criarPedido("[" + linha("1", 2) + "," + linha("2", 3) + "]")
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.itens.length()").value(2))
        .andExpect(jsonPath("$.itens[1].nomeItem").value("Pão de queijo"))
        .andExpect(jsonPath("$.itens[1].subtotal").value(18.0))
        .andExpect(jsonPath("$.total").value(33.0));
  }

  @Test
  void itemRepetidoViraUmaLinhaSo() throws Exception {
    when(cardapio.buscarItem("1")).thenReturn(ESPRESSO);

    criarPedido("[" + linha("1", 1) + "," + linha("1", 2) + "]")
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.itens.length()").value(1))
        .andExpect(jsonPath("$.itens[0].quantidade").value(3))
        .andExpect(jsonPath("$.total").value(22.5));
  }

  @Test
  void umItemIndisponivelBarraOPedidoInteiro() throws Exception {
    when(cardapio.buscarItem("1")).thenReturn(ESPRESSO);
    when(cardapio.buscarItem("2")).thenReturn(new ItemCardapio("2", "Pão de queijo", new BigDecimal("6.00"), false));

    criarPedido("[" + linha("1", 1) + "," + linha("2", 1) + "]").andExpect(status().isUnprocessableEntity());

    verify(repositorio, never()).save(any());
  }

  @Test
  void umItemInexistenteBarraOPedidoInteiro() throws Exception {
    when(cardapio.buscarItem("1")).thenReturn(ESPRESSO);
    when(cardapio.buscarItem("x")).thenThrow(new ItemInexistenteException("x"));

    criarPedido("[" + linha("1", 1) + "," + linha("x", 1) + "]").andExpect(status().isUnprocessableEntity());

    verify(repositorio, never()).save(any());
  }

  @Test
  void servicoAForaNaoCriaPedido() throws Exception {
    when(cardapio.buscarItem("1")).thenThrow(new CardapioIndisponivelException());

    criarPedido("[" + linha("1", 1) + "]").andExpect(status().isServiceUnavailable());

    verify(repositorio, never()).save(any());
  }

  @Test
  void validacaoDaListaDeItens() throws Exception {
    criarPedido("[" + linha("1", 0) + "]").andExpect(status().isBadRequest());
    criarPedido("[" + linha("1", 51) + "]").andExpect(status().isBadRequest());
    criarPedido("[" + linha("", 1) + "]").andExpect(status().isBadRequest());
    criarPedido("[]").andExpect(status().isBadRequest());
    criarPedido("null").andExpect(status().isBadRequest());
    String vinteEUm = IntStream.range(0, 21).mapToObj(i -> linha("i" + i, 1)).collect(Collectors.joining(",", "[", "]"));
    criarPedido(vinteEUm).andExpect(status().isBadRequest());

    verify(repositorio, never()).save(any());
  }

  @Test
  void mongoForaRetorna503() throws Exception {
    when(cardapio.buscarItem("1")).thenReturn(ESPRESSO);
    doThrow(new DataAccessResourceFailureException("Timed out")).when(repositorio).save(any());

    criarPedido("[" + linha("1", 1) + "]")
        .andExpect(status().isServiceUnavailable())
        .andExpect(jsonPath("$.title").value("Banco de dados indisponível"));
  }

  @Test
  void removePedido() throws Exception {
    when(repositorio.findById("p1")).thenReturn(Optional.of(new Pedido("p1", "Ana", List.of(), BigDecimal.ZERO, Instant.now())));

    mvc.perform(delete("/pedidos/p1")).andExpect(status().isNoContent());

    verify(repositorio).deleteById("p1");
  }

  @Test
  void removerPedidoInexistenteRetorna404() throws Exception {
    when(repositorio.findById("x")).thenReturn(Optional.empty());

    mvc.perform(delete("/pedidos/x")).andExpect(status().isNotFound());

    verify(repositorio, never()).deleteById(any());
  }
}
