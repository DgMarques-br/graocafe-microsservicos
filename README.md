# Grão Café

Validação de arquitetura de microsserviços com deploy automatizado. Tema: cafeteria, com cardápio de bebidas e comidas e pedidos de balcão.

## Arquitetura

```
                       HTTPS
  Navegador ───────────────────────────►  Frontend (Expo Web estático, Vercel)
      │  fetch + cookie HttpOnly (credentials: 'include')
      ▼
┌──────────────────────────────────────────────┐
│ gateway :8080  (Render)                      │
│  • único ponto de entrada HTTP e CORS        │
│  • /api/sessao  → cookie graocafe_session    │
│  • /api/itens/** , /api/pedidos/** → proxy   │
│  • Resilience4j: timeout, retry, circuit     │
│    breaker, fallback (cache ou 503)          │
└───────┬─────────────────────────┬────────────┘
        │ /itens/**               │ /pedidos/**
        ▼                         ▼
┌────────────────┐  HTTP   ┌────────────────────┐
│ servico-a :8081│◄────────│ servico-b :8082    │
│ Cardápio       │ valida  │ Pedidos            │
│ DB: cardapio   │ item e  │ DB: pedidos        │
└───────┬────────┘ preço   └─────────┬──────────┘
        │                            │
        └──────────┬─────────────────┘
                   ▼
            MongoDB Atlas (nuvem, via MONGODB_URI)
```

| Pasta        | Papel                                                                  | Porta |
|--------------|------------------------------------------------------------------------|-------|
| `gateway/`   | API Gateway (Java 21, Spring Boot 3, Maven). Proxy, sessão e CORS.      | 8080  |
| `servico-a/` | Cardápio: CRUD de itens no MongoDB.                                     | 8081  |
| `servico-b/` | Pedidos: grava no MongoDB e consulta o `servico-a` para validar item e preço. | 8082  |
| `frontend/`  | Expo (React Native, TypeScript, Expo Router), export web estático. Só fala com o gateway. | 5173 (dev) |

O MongoDB é sempre o Atlas. Não existe container local de banco.

## Clean Architecture (`servico-a` e `servico-b`)

A dependência aponta para dentro: `infrastructure` → `application` → `domain`.

| Camada | Conteúdo |
|--------|----------|
| `domain/` | Entidades puras (records), exceções de negócio e portas de saída (`ItemRepository`, `PedidoRepository`, `CardapioPort`). Sem Spring nem Mongo. |
| `application/` | Casos de uso (`ItemService`, `PedidoService`). Um pedido só é criado se `CardapioPort` confirmar o item. |
| `infrastructure/web/` | Controllers REST, DTOs com Bean Validation e `@RestControllerAdvice` (exceção de domínio → HTTP; falha do Mongo → 503). |
| `infrastructure/persistence/` | `*Document`, repositórios Spring Data e adaptadores que implementam as portas do domínio. |
| `infrastructure/client/` (`servico-b`) | `ServicoAClient` (implementa `CardapioPort`) com timeouts, retry e circuit breaker. |

O `gateway` é enxuto e sem camadas. O frontend separa `services/` (HTTP), `hooks/` (estado), `components/` (visual) e `types/`.

## Resiliência

Vale para Gateway → serviços e Serviço B → Serviço A (Resilience4j).

| Padrão | Comportamento |
|--------|---------------|
| Timeout | Connect e read explícitos. Gateway: 2s / 10s. Serviço B → A: 2s / 2s. |
| Retry | Até 3 tentativas, backoff exponencial (multiplicador 2). Só para falha transitória: timeout, erro de conexão, 5xx e 429. Nunca repete 400, 401, 403 ou 404. |
| Circuit Breaker | Um por serviço de destino. Janela de 10 chamadas, abre com 50% de falhas, fica aberto por 15s. |
| Fallback seguro | Nunca inventa dados. Leitura (GET): devolve cache de até 10 min com o header `X-Fallback: cache`. Sem cache válido, ou em escrita: `503 Service Unavailable` com corpo JSON explicativo. |

Pedido nunca é criado se o `servico-a` não confirmar o item. Se o `servico-a` cair, `POST /api/pedidos` responde 503.

## Sessão por cookie HttpOnly

- `POST /api/sessao` com `{"nome": "..."}` cria a sessão e devolve `Set-Cookie: graocafe_session=<uuid>; HttpOnly; Path=/; Max-Age=28800`.
- `GET /api/sessao` retorna o nome atual (ou 401). `DELETE /api/sessao` encerra.
- O JavaScript não lê o cookie (`HttpOnly`). O navegador o envia sozinho porque o frontend usa `credentials: 'include'`.
- Em HTTPS (Render) o cookie sai com `Secure; SameSite=None`, necessário porque Vercel e Render são sites diferentes. Em HTTP local sai com `SameSite=Lax`.
- Limite conhecido: as sessões ficam em memória no gateway e somem quando ele reinicia (inclusive ao dormir no plano gratuito).

## CI/CD (GitHub Actions)

Arquivo: `.github/workflows/ci-cd.yml`. Dispara em push e pull request para `main`.

1. **CI**: `mvn test` dos 3 serviços (testes com mocks, sem banco real) e, no frontend, `tsc --noEmit` e `expo export`.
2. **Docker** (só push na `main`, após CI verde): build multi-stage e push para o Docker Hub em `<usuario>/graocafe-<servico>:latest` e `:<sha>`.
3. **Deploy**: `curl -X POST` nos Deploy Hooks do Render. Cada hook só roda se o secret existir.

| Secret | Uso |
|--------|-----|
| `DOCKERHUB_USERNAME` | Login e nome das imagens |
| `DOCKERHUB_TOKEN` | Token de acesso do Docker Hub |
| `RENDER_DEPLOY_HOOK_SERVICO_A` | Redeploy do `servico-a` |
| `RENDER_DEPLOY_HOOK_SERVICO_B` | Redeploy do `servico-b` |
| `RENDER_DEPLOY_HOOK_GATEWAY` | Redeploy do `gateway` |

O frontend na Vercel é publicado pela integração Git da própria Vercel a cada push na `main`.

## Variáveis de ambiente

Modelo completo em [.env.example](.env.example). Nunca commite o `.env` real.

| Variável | Onde | Descrição |
|----------|------|-----------|
| `MONGODB_URI` | `servico-a`, `servico-b` | URI do MongoDB Atlas, com `/graocafe` antes do `?`. |
| `SERVICO_A_URL` | `gateway`, `servico-b` | URL base do `servico-a`. |
| `SERVICO_B_URL` | `gateway` | URL base do `servico-b`. |
| `CORS_ALLOWED_ORIGINS` | `gateway` | Origens permitidas, separadas por vírgula (URL da Vercel, sem barra final). |
| `EXPO_PUBLIC_API_URL` | frontend (build) | URL pública do gateway, sem barra final. |

## Rodar na nuvem

Produção: frontend na Vercel, 3 serviços no Render (imagens do Docker Hub) e banco no Atlas.

1. Atlas: crie o cluster, o usuário de banco e libere `0.0.0.0/0` em Network Access.
2. Render: crie, nesta ordem, `servico-a`, `servico-b` e `gateway` como Web Service de imagem existente (`docker.io/<usuario>/graocafe-<servico>:latest`), plano Free, health check em `/actuator/health/liveness`.
3. Vercel: importe o repositório com Root Directory `frontend` e a variável `EXPO_PUBLIC_API_URL`.
4. Volte ao `gateway` no Render e ajuste `CORS_ALLOWED_ORIGINS` para a URL da Vercel.
5. Cadastre os 3 Deploy Hooks nos Secrets do GitHub.

No plano gratuito do Render o serviço dorme após 15 min sem tráfego. A primeira requisição pode levar cerca de 50 s. Abra a URL do gateway antes de apresentar.

## Rodar com Docker Compose

Pré-requisitos: Docker e uma URI do Atlas.

```bash
cp .env.example .env        # preencha MONGODB_URI
docker compose up --build
```

Sobe `gateway` (8080), `servico-a` (8081) e `servico-b` (8082). O compose já aponta as URLs internas para `http://servico-a:8081` e `http://servico-b:8082`. Frontend em outro terminal:

```bash
cd frontend
npm ci
npm start                   # http://localhost:5173
```

## Rodar sem Docker

Java 21 e Maven. Em cada serviço (`servico-a`, `servico-b`, `gateway`), com o `.env` na raiz:

```bash
mvn spring-boot:run
```

## Testes

```bash
mvn -B test                 # dentro de cada pasta Java; usa mocks, não precisa de MONGODB_URI
cd frontend && npx tsc --noEmit
```

## Endpoints (via gateway)

| Método | Caminho | Descrição |
|--------|---------|-----------|
| `POST` / `GET` / `DELETE` | `/api/sessao` | Cria, consulta e encerra a sessão |
| `GET` / `POST` | `/api/itens` | Lista e cria itens do cardápio |
| `GET` / `PUT` / `DELETE` | `/api/itens/{id}` | Item do cardápio |
| `GET` / `POST` | `/api/pedidos` | Lista e cria pedidos |
| `GET` | `/actuator/health` | Saúde do gateway |

## Checklist de apresentação

1. Acorde os 3 serviços: abra `https://<gateway>.onrender.com/actuator/health` e espere `UP`.
2. Abra o frontend na Vercel (Chrome em janela normal).
3. Inicie a sessão com um nome. Em F12 → Application → Cookies, mostre `graocafe_session` com `HttpOnly`, `Secure` e `SameSite=None`. No Console, `document.cookie` não lista esse cookie.
4. Cadastre um item no cardápio. Mostre no Atlas (Browse Collections) o documento em `cardapio`.
5. Crie um pedido com esse item. Mostre o documento em `pedidos`.
6. Na aba Network, mostre a requisição ao gateway com `Cookie` enviado e as respostas com CORS.
7. Queda e fallback: no Render, abra o `servico-a` → menu do serviço → **Suspend Service**.
   - Recarregue o cardápio: a tela mostra os itens do cache com o aviso de fallback (`X-Fallback: cache` na aba Network).
   - Tente criar um pedido: resposta `503`, nenhum pedido criado, nenhum dado inventado.
   - Gere várias falhas seguidas para abrir o circuit breaker. As próximas falham na hora.
8. Religue o `servico-a` (**Resume Service**). Após cerca de 15 s, o circuito fecha e tudo volta ao normal.
9. Mostre a aba Actions do GitHub com o pipeline verde e as imagens no Docker Hub.
