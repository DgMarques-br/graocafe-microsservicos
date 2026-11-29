package br.com.graocafe.cardapio.infrastructure.web;

import br.com.graocafe.cardapio.domain.ItemNaoEncontradoException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class DominioExceptionHandler {

  @ExceptionHandler(ItemNaoEncontradoException.class)
  public ProblemDetail naoEncontrado(ItemNaoEncontradoException e) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
  }
}
