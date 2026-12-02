# CLAUDE.md — Grão Café (validação de microsserviços)

Projeto de validação de arquitetura de microsserviços com deploy automatizado.
Tema: cafeteria — cardápio de bebidas/comidas (`servico-a`) e pedidos (`servico-b`).

## Estrutura do monorepo

| Pasta        | Papel                                                        | Porta local |
|--------------|--------------------------------------------------------------|-------------|
| `gateway/`   | API Gateway (Java 21 + Spring Boot 3 + Maven). Único ponto de entrada HTTP e CORS. | 8080 |
| `servico-a/` | Cardápio: CRUD de itens, persiste no MongoDB (`cardapio`).    | 8081 |
| `servico-b/` | Pedidos: persiste no MongoDB (`pedidos`), consulta `servico-a` via HTTP para validar item e preço. | 8082 |
| `frontend/`  | Expo (React Native + TypeScript + Expo Router), export web estático. Consome **apenas** o `gateway`. | 5173 |
| MongoDB      | Somente MongoDB Atlas (online), via `MONGODB_URI`. Sem container local. | — |

Branch principal: `main` (CI/CD dispara em push nela).

## Arquitetura interna (Clean Architecture)

**`servico-a` (`br.com.graocafe.cardapio`) e `servico-b` (`br.com.graocafe.pedidos`)** seguem 3 camadas. A dependência aponta sempre para dentro: `infrastructure` → `application` → `domain`.

| Camada | Conteúdo |
|--------|----------|
| `domain/` | Entidades puras (records sem Spring/Mongo), exceções de negócio e **portas de saída** (`ItemRepository`; `PedidoRepository` e `CardapioPort`). `Pedido` tem uma lista de `ItemPedido` (nome e preço confirmados); a entrada é uma lista de `ItemSolicitado` (item + quantidade). |
| `application/` | Casos de uso (`ItemService`, `PedidoService`) que orquestram o domínio. Pedido nunca é criado se `CardapioPort` não confirmar **todos** os itens. |
| `infrastructure/web/` | Controllers REST, DTOs de entrada com Bean Validation (`ItemRequest`, `PedidoRequest`) e `@RestControllerAdvice` (exceção de domínio → HTTP; falha do Mongo → 503). |
| `infrastructure/persistence/` | `*Document` (`@Document`), `*MongoRepository` (Spring Data), adaptador `*RepositoryMongo` que implementa a porta do domínio, `MongoConfig`. `PedidoDocument` ainda lê pedidos antigos de um item só (campos `itemId`/`quantidade` no topo). |
| `infrastructure/client/` (só `servico-b`) | `ServicoAClient` (implementa `CardapioPort`), `ChamadaResiliente` (Resilience4j: retry + circuit breaker), timeouts, `ResilienciaProperties`. |

Testes: controllers com `@WebMvcTest` + `@Import(Service)` + `@MockitoBean` da porta do domínio; `HealthTest` mocka o `*MongoRepository` com a autoconfiguração do Mongo desligada.

**`gateway`** continua enxuto e sem camadas: proxy com resiliência, CORS e sessão. `SessaoFilter` emite o cookie `graocafe_session` de visitante no primeiro acesso a `/api/**`; `SessaoController` faz login (`ATENDENTE_SENHA`) e logout, sempre rotacionando o token; `SessaoStore` guarda as sessões em memória (validade + teto). O `ProxyController` devolve `401` para `POST/PUT/DELETE` sem sessão de atendente (dentro do MVC, para o 401 sair com CORS).

**`frontend/`** (Expo): `app/` só compõe telas (`login.tsx`, `index.tsx` protegida, `_layout.tsx` com o `SessaoProvider`); `src/hooks/useSessao.tsx` é a fonte única da sessão; `src/types/` modelos; `src/services/` chamadas HTTP ao gateway (único `fetch` em `http.ts`, sempre `credentials: 'include'`); `src/hooks/` estado e ações da tela; `src/components/` componentes visuais reutilizáveis; `src/theme.ts` e `src/format.ts` tokens de design e formatação (`Intl`).

## Regras inegociáveis

### 1. Stack obrigatória
- Backend: Java 21 + Spring Boot 3 + Maven, nos 3 serviços Java.
- Toda JVM roda com `-Xmx256m` (via `JAVA_TOOL_OPTIONS` ou `ENTRYPOINT` do Dockerfile) para caber no plano gratuito do Render (512MB RAM).
- Frontend: Node.js + Expo (React Native + TypeScript + Expo Router), com `"web": { "output": "static" }` no `app.json`; build via `npx expo export --platform web` (gera `dist/`, publicado na Vercel). Dev local na porta 5173 (`npm start`), pois 8081 é do `servico-a`.
- Banco: MongoDB Atlas (ver regra 2).

### 2. Banco de dados 100% online (MongoDB Atlas)
- Nunca usar container local do MongoDB em nenhuma etapa: nem no desenvolvimento local, nem no `docker-compose.yml`.
- Toda execução da aplicação (local, Docker Compose e Render) aponta para o MongoDB Atlas via variável de ambiente `MONGODB_URI`.
- Motivo: a apresentação final roda em outra máquina (do professor); os dados precisam estar na nuvem desde os primeiros testes.
- `docker-compose.yml` sobe apenas `gateway`, `servico-a` e `servico-b`, lendo `MONGODB_URI` do `.env`.
- Testes automatizados (`mvn test`) usam mocks (Mockito) e nunca conectam a um banco real. Assim não dependem de rede no GitHub Actions e não sujam o banco da apresentação.
- Os testes não podem exigir `MONGODB_URI` definida (desativar autoconfiguração do Mongo ou mockar repositórios nos testes).

### 3. Segurança
- Nunca inventar nem deixar fixas no código senhas, URIs, tokens ou URLs de produção.
- Toda configuração sensível ou dependente de ambiente vem de variáveis de ambiente.
- Toda variável de ambiente usada deve estar documentada em `.env.example` (com valor de exemplo seguro, nunca o real).
- Arquivos `.env` reais nunca são commitados (`.gitignore`).
- Defaults no código só são aceitos para desenvolvimento local (ex.: `localhost`).

### 4. Modo Instrutor Passo a Passo
Sempre que o projeto exigir configuração externa (MongoDB Atlas, Docker Hub, GitHub Secrets, Render ou Vercel):
1. Pausar a execução.
2. Explicar exatamente onde clicar na interface web da ferramenta e quais opções marcar.
3. Explicar como gerar a chave/token/URI.
4. Informar o nome exato da variável/secret em que o valor deve ser salvo.
5. Só avançar depois que o usuário confirmar que fez a configuração.

### 5. Resiliência obrigatória
Vale para toda chamada HTTP **Gateway → Microsserviços** e **Serviço B → Serviço A**, usando Resilience4j:
- **Timeout**: connect e read timeout explícitos.
- **Retry**: backoff exponencial, apenas para falhas transitórias (timeout, erro de conexão, 5xx, 429). Nunca repetir 400, 401, 403 ou 404.
- **Circuit Breaker**: Resilience4j, por serviço de destino.
- **Fallback seguro**: nunca inventar dados falsos. Opções permitidas:
  - retornar cache válido com aviso explícito (ex.: header `X-Fallback: cache` ou campo de aviso na resposta);
  - retornar resposta HTTP controlada de indisponibilidade (`503 Service Unavailable` com corpo JSON explicativo).
- Pedido no `servico-b` nunca é criado se o `servico-a` não confirmar o item.

### 6. Infraestrutura alvo
- Dockerfile multi-stage para cada serviço Java (`gateway`, `servico-a`, `servico-b`).
- Imagens publicadas no Docker Hub.
- CI/CD via GitHub Actions a cada push na branch `main` (build, testes, push das imagens, deploy).
- Backend hospedado no Render (via imagem Docker).
- Frontend hospedado na Vercel.

### 7. Controle de Contexto (`/clear`)
Ao final de CADA fase — e SOMENTE depois que todos os arquivos, testes e eventuais configurações externas daquela fase estiverem 100% concluídos — exibir exatamente:

```
✅ FASE X CONCLUÍDA! Pode rodar /clear agora e enviar o próximo prompt.
```

Nunca exibir essa mensagem durante uma pausa aguardando ação do usuário.
