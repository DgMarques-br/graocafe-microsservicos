package br.com.graocafe.gateway;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Clock;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Resolve a sessão de toda requisição /api/**. Sem cookie válido, emite já no primeiro acesso
 * uma sessão de visitante. O bloqueio de escrita fica no ProxyController, para a resposta 401
 * sair com os headers de CORS.
 */
public class SessaoFilter extends OncePerRequestFilter {

  private final SessaoStore store;
  private final Clock relogio;

  public SessaoFilter(SessaoStore store, Clock relogio) {
    this.store = store;
    this.relogio = relogio;
  }

  @Override
  protected boolean shouldNotFilter(HttpServletRequest req) {
    // Preflight do CORS não leva cookie: não cria sessão para ele.
    return !req.getRequestURI().startsWith("/api/") || "OPTIONS".equalsIgnoreCase(req.getMethod());
  }

  @Override
  protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain cadeia)
      throws ServletException, IOException {
    Sessao sessao = store.buscar(SessaoCookie.token(req)).orElse(null);
    if (sessao == null) {
      sessao = store.criarVisitante();
      SessaoCookie.emitir(sessao, relogio, req, res);
    }
    req.setAttribute(SessaoCookie.ATRIBUTO, sessao);
    cadeia.doFilter(req, res);
  }
}
