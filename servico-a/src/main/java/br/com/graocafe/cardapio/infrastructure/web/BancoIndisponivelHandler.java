package br.com.graocafe.cardapio.infrastructure.web;

import com.mongodb.MongoException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class BancoIndisponivelHandler {

  private static final Logger log = LoggerFactory.getLogger(BancoIndisponivelHandler.class);

  @ExceptionHandler({DataAccessException.class, MongoException.class})
  public ProblemDetail bancoIndisponivel(RuntimeException e) {
    log.error("Falha ao acessar o MongoDB", e);
    ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
        "O banco de dados não respondeu e a operação não foi confirmada. Tente novamente em instantes.");
    problema.setTitle("Banco de dados indisponível");
    return problema;
  }
}
