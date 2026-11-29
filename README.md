# Grão Café

Validação de arquitetura de microsserviços com deploy automatizado. Tema: cafeteria, com cardápio de bebidas e comidas e pedidos de balcão.

## Links em Produção

| Serviço | URL |
|---------|-----|
| **Frontend (Vercel)** | https://graocafe-microsservicos-frontend.vercel.app |
| **API Gateway (Render)** | https://graocafe-gateway.onrender.com |
| **Serviço A — Cardápio (Render)** | https://graocafe-servico-a.onrender.com |
| **Serviço B — Pedidos (Render)** | https://graocafe-servico-b.onrender.com |
| **Health Check (Gateway)** | https://graocafe-gateway.onrender.com/actuator/health |

> **Nota (Plano Free do Render):** Os serviços hibernam após 15 minutos de inatividade e levam cerca de 50 segundos para iniciar na primeira requisição.

## Arquitetura

```text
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

| Pasta | Papel | Porta |
|-------|-------|-------|
| `gateway/` | API Gateway (Java 21, Spring Boot 3, Maven). Proxy, sessão e CORS. | 8080 |
| `servico-a/` | Cardápio: CRUD de itens no MongoDB. | 8081 |
| `servico-b/` | Pedidos: grava no MongoDB e consulta o `servico-a` para validar item e preço. | 8082 |
| `frontend/` | Expo (React Native, TypeScript, Expo Router), export web estático. Só fala com o gateway. | 5173 (dev) |

O MongoDB utilizado é sempre o **MongoDB Atlas** em nuvem (não há container local de banco de dados).

## Clean Architecture (`servico-a` e `servico-b`)

A dependência aponta sempre para dentro: `infrastructure` → `application` → `domain`.

| Camada | Conteúdo |
|--------|----------|
| `domain/` | Entidades puras (`records`), exceções de negócio e portas de saída (`ItemRepository`, `PedidoRepository`, `CardapioPort`). Sem dependências de Spring ou MongoDB. |
| `application/` | Casos de uso (`ItemService`, `PedidoService`). Um pedido só é criado se `CardapioPort` confirmar a existência e o preço do item. |
| `infrastructure/web/` | Controllers REST, DTOs com Bean Validation e `@RestControllerAdvice` (exceção de domínio → status HTTP; falha do Mongo → `503`). |
| `infrastructure/persistence/` | `*Document`, repositórios Spring Data e adaptadores que implementam as portas do domínio. |
| `infrastructure/client/` (`servico-b`) | `ServicoAClient` (implementa `CardapioPort`) com timeouts, retry e circuit breaker. |

O `gateway` é enxuto e sem camadas de domínio. O `frontend` organiza o código em `services/` (HTTP), `hooks/` (estado), `components/` (visual) e `types/`.

## Resiliência

Aplicada nas chamadas **Gateway → serviços** e **Serviço B → Serviço A** via **Resilience4j**:

| Padrão | Comportamento |
|--------|---------------|
| **Timeout** | Connect e read explícitos. Gateway: `2s` / `10s`. Serviço B → A: `2s` / `2s`. |
| **Retry** | Até 3 tentativas com backoff exponencial (multiplicador `2`). Apenas para falhas transitórias: timeout, erro de conexão, `5xx` e `429`. Nunca repete `400`, `401`, `403` ou `404`. |
| **Circuit Breaker** | Uma instância por serviço de destino. Janela de 10 chamadas, abre com 50% de falhas e permanece aberto por `15s`. |
| **Fallback seguro** | Nunca inventa dados. Leitura (`GET`): devolve cache de até 10 min com o header `X-Fallback: cache`. Sem cache válido ou em escrita (`POST`/`PUT`/`DELETE`): `503 Service Unavailable` com corpo JSON explicativo. |

Um pedido nunca é gravado se o `servico-a` não confirmar o item. Caso o `servico-a` fique indisponível, `POST /api/pedidos` responde `503`.

## Sessão por Cookie HttpOnly

- `POST /api/sessao` com `{"nome": "..."}` cria a sessão e devolve `Set-Cookie: graocafe_session=<uuid>; HttpOnly; Path=/; Max-Age=28800`.
- `GET /api/sessao` retorna o atendente da sessão atual (ou `401`). `DELETE /api/sessao` encerra a sessão.
- O JavaScript não tem acesso ao cookie (`HttpOnly`). O navegador o envia automaticamente porque o frontend utiliza `credentials: 'include'`.
- Em HTTPS (Render), o cookie é emitido com `Secure; SameSite=None` (necessário para comunicação cross-site entre Vercel e Render). Em HTTP local, sai com `SameSite=Lax`.
- **Limite conhecido:** As sessões ficam armazenadas em memória no `gateway` e são limpas quando o container reinicia ou hiberna no plano gratuito.

## CI/CD (GitHub Actions)

Arquivo: `.github/workflows/ci-cd.yml`. Disparado em `push` e `pull_request` na branch `main`.

1. **CI:** Executa `mvn test` nos 3 serviços Java (testes unitários com mocks, sem banco real) e, no frontend, `tsc --noEmit` e `expo export`.
2. **Docker** (apenas em `push` na `main`, após CI verde): Build multi-stage e push para o Docker Hub em `dgmarquesbr/graocafe-<servico>:latest` e `:<sha>`.
3. **Deploy:** Dispara `curl -X POST` nos Deploy Hooks do Render para atualizar os containers automaticamente.

| Secret (GitHub) | Uso |
|-----------------|-----|
| `DOCKERHUB_USERNAME` | Login e namespace das imagens (`dgmarquesbr`) |
| `DOCKERHUB_TOKEN` | Token de acesso do Docker Hub |
| `RENDER_DEPLOY_HOOK_SERVICO_A` | Redeploy automático do `graocafe-servico-a` |
| `RENDER_DEPLOY_HOOK_SERVICO_B` | Redeploy automático do `graocafe-servico-b` |
| `RENDER_DEPLOY_HOOK_GATEWAY` | Redeploy automático do `graocafe-gateway` |

O frontend na Vercel é atualizado automaticamente pela integração Git a cada `push` na `main`.

## Variáveis de Ambiente

Modelo completo disponível em [`.env.example`](.env.example). Nunca versione o arquivo `.env` real.

| Variável | Onde | Descrição |
|----------|------|-----------|
| `MONGODB_URI` | `servico-a`, `servico-b` | URI do MongoDB Atlas, incluindo `/graocafe` antes dos parâmetros `?`. |
| `SERVICO_A_URL` | `gateway`, `servico-b` | URL base do `servico-a` (`https://graocafe-servico-a.onrender.com`). |
| `SERVICO_B_URL` | `gateway` | URL base do `servico-b` (`https://graocafe-servico-b.onrender.com`). |
| `CORS_ALLOWED_ORIGINS` | `gateway` | Origens permitidas separadas por vírgula (`https://graocafe-microsservicos-frontend.vercel.app`). |
| `EXPO_PUBLIC_API_URL` | `frontend` (build) | URL pública do gateway (`https://graocafe-gateway.onrender.com`). |

## Execução Local

### Com Docker Compose

Pré-requisitos: Docker e uma URI válida do MongoDB Atlas.

```bash
cp .env.example .env        # preencha MONGODB_URI
docker compose up --build
```

Sobe `gateway` (`8080`), `servico-a` (`8081`) e `servico-b` (`8082`). Em outro terminal, inicie o frontend:

```bash
cd frontend
npm ci
npm start                   # http://localhost:5173
```

### Sem Docker (Maven + Expo)

Pré-requisitos: Java 21, Maven e Node.js. Com o `.env` configurado na raiz, execute em cada pasta Java (`servico-a`, `servico-b`, `gateway`):

```bash
mvn spring-boot:run
```

## Testes Automatizados

```bash
mvn -B test                 # executar dentro de gateway/, servico-a/ e servico-b/
cd frontend && npx tsc --noEmit
```

## Endpoints (via Gateway)

| Método | Caminho | Descrição |
|--------|---------|-----------|
| `POST` / `GET` / `DELETE` | `/api/sessao` | Cria, consulta e encerra a sessão por cookie |
| `GET` / `POST` | `/api/itens` | Lista e cadastra itens do cardápio |
| `GET` / `PUT` / `DELETE` | `/api/itens/{id}` | Consulta, atualiza e remove um item do cardápio |
| `GET` / `POST` | `/api/pedidos` | Lista e cria pedidos validados no cardápio |
| `GET` | `/actuator/health` | Verifica a saúde do gateway |

## Checklist de Apresentação

1. **Acordar os 3 serviços no Render:** Abra os três endpoints abaixo e aguarde todos responderem `{"status":"UP"}`:
   - https://graocafe-servico-a.onrender.com/actuator/health
   - https://graocafe-servico-b.onrender.com/actuator/health
   - https://graocafe-gateway.onrender.com/actuator/health
2. **Abrir o frontend:** Acesse https://graocafe-microsservicos-frontend.vercel.app no Chrome.
3. **Demonstrar sessão HttpOnly:** Informe um nome em *Atendente* e clique em **Iniciar sessão**. Em `F12` → **Application** → **Cookies**, mostre o cookie `graocafe_session` com as flags `HttpOnly`, `Secure` e `SameSite=None`. No **Console**, execute `document.cookie` para comprovar que o JavaScript não lê o token.
4. **Persistência no Cardápio (`servico-a`):** Cadastre um item no cardápio e exiba o documento gravado na coleção `cardapio` no MongoDB Atlas.
5. **Validação entre microsserviços (`servico-b` → `servico-a`):** Crie um pedido usando o item cadastrado, destaque o selo **Confirmado no cardápio** e exiba o documento na coleção `pedidos` no Atlas.
6. **Inspecionar tráfego:** Na aba **Network** (`F12`), mostre as chamadas passando exclusivamente pelo `graocafe-gateway` com envio de `Cookie` e headers de CORS.
7. **Simular queda e fallback:** No painel do Render, abra o `graocafe-servico-a` → **Settings** → **Suspend Service**:
   - Recarregue o cardápio: os itens continuam visíveis via cache com o header `X-Fallback: cache` na aba Network.
   - Tente criar um pedido: o sistema bloqueia a operação e retorna `503 Service Unavailable` sem gravar dados inconsistentes.
   - Repita a tentativa para abrir o **Circuit Breaker** e mostrar a falha imediata.
8. **Recuperação:** Clique em **Resume Service** no `graocafe-servico-a`. Após cerca de 15 segundos, o circuito fecha e a criação de pedidos volta ao normal.
9. **CI/CD:** Mostre a aba **Actions** no GitHub com a esteira verde e os **Deploy Hooks** acionados no Render.
