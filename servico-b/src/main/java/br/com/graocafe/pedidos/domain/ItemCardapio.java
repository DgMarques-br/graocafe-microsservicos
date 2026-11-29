package br.com.graocafe.pedidos.domain;

import java.math.BigDecimal;

/** Item como o servico-a o confirma (id, nome, preço e disponibilidade). */
public record ItemCardapio(String id, String nome, BigDecimal preco, Boolean disponivel) {
}
