package br.com.graocafe.pedidos.infrastructure.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.graocafe.pedidos.application.PedidoService;
import br.com.graocafe.pedidos.domain.CardapioIndisponivelException;
import br.com.graocafe.pedidos.domain.CardapioPort;
import br.com.graocafe.pedidos.domain.ItemCardapio;
import br.com.graocafe.pedidos.domain.Pedido;
import br.com.graocafe.pedidos.domain.PedidoRepository;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@WebMvcTest(PedidoController.class)
@Import(PedidoService.class)
class PedidoControllerTest {

  @Autowired
  MockMvc mvc;

  @MockitoBean
  PedidoRepository repositorio;

  @MockitoBean
  CardapioPort cardapio;

  private ResultActions criarPedido(int quantidade) throws Exception {
    return mvc.perform(post("/pedidos").contentType(MediaType.APPLICATION_JSON)
        .content("{\"cliente\":\"Ana\",\"itemId\":\"1\",\"quantidade\":" + quantidade + "}"));
  }

  @Test
  void criaPedidoComPrecoConfirmadoPeloCardapio() throws Exception {
    when(cardapio.buscarItem("1")).thenReturn(new ItemCardapio("1", "Espresso", new BigDecimal("7.50"), true));
    when(repositorio.save(any())).thenAnswer(inv -> ((Pedido) inv.getArgument(0)).withId("p1"));

    criarPedido(2)
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value("p1"))
        .andExpect(jsonPath("$.precoUnitario").value(7.5))
        .andExpect(jsonPath("$.total").value(15.0));
  }

  @Test
  void servicoAForaNaoCriaPedido() throws Exception {
    when(cardapio.buscarItem("1")).thenThrow(new CardapioIndisponivelException());

    criarPedido(1).andExpect(status().isServiceUnavailable());

    verify(repositorio, never()).save(any());
  }

  @Test
  void itemIndisponivelNaoCriaPedido() throws Exception {
    when(cardapio.buscarItem("1")).thenReturn(new ItemCardapio("1", "Espresso", new BigDecimal("7.50"), false));

    criarPedido(1).andExpect(status().isUnprocessableEntity());

    verify(repositorio, never()).save(any());
  }

  @Test
  void quantidadeInvalidaRetorna400() throws Exception {
    criarPedido(0).andExpect(status().isBadRequest());

    verify(repositorio, never()).save(any());
  }

  @Test
  void mongoForaRetorna503() throws Exception {
    when(cardapio.buscarItem("1")).thenReturn(new ItemCardapio("1", "Espresso", new BigDecimal("7.50"), true));
    when(repositorio.save(any())).thenThrow(new DataAccessResourceFailureException("Timed out"));

    criarPedido(1)
        .andExpect(status().isServiceUnavailable())
        .andExpect(jsonPath("$.title").value("Banco de dados indisponível"));
  }
}
