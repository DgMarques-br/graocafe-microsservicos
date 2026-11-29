package br.com.graocafe.pedidos.infrastructure.client;

/** Resposta 502/503/504 do destino: falha passageira, elegível para retry. */
public class FalhaTransitoriaException extends RuntimeException {

  public FalhaTransitoriaException(int status) {
    super("HTTP " + status);
  }
}
