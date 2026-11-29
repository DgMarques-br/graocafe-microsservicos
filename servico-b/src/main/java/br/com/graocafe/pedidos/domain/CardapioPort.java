package br.com.graocafe.pedidos.domain;

/** Porta de saída: confirmação de item e preço no cardápio (servico-a). */
public interface CardapioPort {

  /**
   * @throws ItemInexistenteException se o cardápio não conhece o item
   * @throws CardapioIndisponivelException se o cardápio não respondeu (nada deve ser criado)
   */
  ItemCardapio buscarItem(String id);
}
