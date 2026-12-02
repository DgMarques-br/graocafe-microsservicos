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
│  • /api/sessao/** → cookie graocafe_session  │
│  • escrita só com sessão de atendente (401)  │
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
| `application/` | Casos de uso (`ItemService`, `PedidoService`). Um pedido (com um ou mais itens) só é criado se `CardapioPort` confirmar a existência, a disponibilidade e o preço de todos os itens. |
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

## Sessão por Cookie HttpOnly e Login do Atendente

Ciclo de vida do cookie `graocafe_session` (tudo no `gateway`; `servico-a` e `servico-b` não conhecem a sessão):

| Momento | O que o gateway faz | Validade |
|---------|---------------------|----------|
| **Primeiro acesso** a qualquer `/api/**` sem cookie válido | Cria uma sessão de **visitante** e responde com `Set-Cookie` | 30 min |
| `POST /api/sessao/login` `{"nome","pin"}` com PIN correto | **Rotação:** descarta o token atual e emite outro, de **atendente** | 8 h |
| `POST /api/sessao/logout` | **Rotação:** descarta o token e emite um novo de visitante | 30 min |
| PIN errado | `401`, sem trocar o cookie | — |

- `GET /api/sessao` sempre responde `200` com `{"tipo":"VISITANTE|ATENDENTE","autenticado":bool,"nome":...,"expiraEm":...}`.
- **Escrita protegida:** `POST`, `PUT` e `DELETE` em `/api/itens/**` e `/api/pedidos/**` exigem sessão de atendente; visitante recebe `401` (ProblemDetail `Login necessário`). `GET` continua livre.
- **PIN:** variável `ATENDENTE_SENHA` do gateway. Sem ela vale `1234`, aceito só em execução local e testes (o gateway registra um `WARN` na subida).
- Atributos: `HttpOnly; Path=/` sempre. Em HTTPS (Render): `Secure; SameSite=None`. Em HTTP local: `SameSite=Lax`. O JavaScript não lê o cookie; o navegador o envia porque o frontend usa `credentials: 'include'`.
- Preflight (`OPTIONS`) e `/actuator/**` não criam sessão.
- **Limites conhecidos:**
  - As sessões ficam em memória no `gateway` (teto de 5.000; as expiradas e as mais antigas saem primeiro) e somem quando o container reinicia ou hiberna no plano gratuito. Basta fazer login de novo.
  - **Cookie de terceiros:** Vercel e Render são sites diferentes, então o cookie é cross-site (`SameSite=None`). Navegadores que bloqueiam cookies de terceiros (Safari, janelas anônimas do Chrome) descartam o cookie e o login não se mantém. Use o Chrome em janela normal na apresentação. Fora do escopo por enquanto: servir `/api` pelo mesmo domínio do frontend (proxy na Vercel).
  - Os microsserviços continuam acessíveis diretamente pelas URLs do Render, sem passar pela sessão do gateway.

### Frontend

- `/login`: nome + PIN do balcão. Com sessão de atendente, redireciona para `/`.
- `/` (rota protegida): enquanto consulta `GET /api/sessao` mostra um skeleton; visitante é redirecionado para `/login`. Um `401` numa escrita (sessão expirada) reconsulta a sessão e leva de volta ao login.
- `vercel.json` usa `cleanUrls` para `/login` servir o `login.html` gerado pelo export estático.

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
| `ATENDENTE_SENHA` | `gateway` | PIN compartilhado do login do atendente. Obrigatória em produção (padrão `1234` só para uso local). |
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
| `GET` | `/api/sessao` | Sessão atual (visitante ou atendente) |
| `POST` | `/api/sessao/login` | Login do atendente `{"nome","pin"}`; rotaciona o cookie |
| `POST` | `/api/sessao/logout` | Encerra e emite novo cookie de visitante |
| `GET` / `POST`* | `/api/itens` | Lista e cadastra itens do cardápio |
| `GET` / `PUT`* / `DELETE`* | `/api/itens/{id}` | Consulta, atualiza e remove um item do cardápio |
| `GET` / `POST`* | `/api/pedidos` | Lista e cria pedidos com um ou mais itens, validados no cardápio |
| `GET` / `PUT`* / `DELETE`* | `/api/pedidos/{id}` | Consulta, atualiza e exclui um pedido |
| `GET` | `/actuator/health` | Verifica a saúde do gateway |

\* Exige sessão de atendente; visitante recebe `401`.

Corpo de `POST`/`PUT /api/pedidos`:

```json
{ "cliente": "Ana", "itens": [ { "itemId": "…", "quantidade": 2 }, { "itemId": "…", "quantidade": 1 } ] }
```

De 1 a 20 itens, quantidade de 1 a 50 por item; o mesmo item repetido vira uma linha só. O `servico-b` confirma **cada** item no `servico-a` (existência, disponibilidade e preço): se qualquer um falhar, o pedido inteiro é recusado (`422` ou `503`) e nada é gravado. A resposta traz `itens[]` com `nomeItem`, `precoUnitario` e `subtotal`, e o `total`. Pedidos antigos, gravados com um item só, continuam sendo lidos no formato novo.

## Coleção Postman

Pasta [`postman/`](postman/): `GraoCafe.postman_collection.json` e os environments `GraoCafe-Local` e `GraoCafe-Producao` (este vem com URLs de exemplo e PIN vazio: preencha no Postman, nunca no arquivo).

| Pasta | Conteúdo |
|-------|----------|
| `00 - Saúde` | `/actuator/health` do gateway e dos dois serviços |
| `01 - Sessão` | Primeiro acesso (visitante e atributos do cookie), logout, escrita de visitante `401`, PIN errado `401` sem rotação, login com rotação do token |
| `02 - Cardápio` | Cadastro de bebida, comida e item indisponível, consulta, atualização, `400` e `404` |
| `03 - Pedidos` | Pedido com vários itens (subtotais e total), item repetido, atualização, `422` quando um item é inválido (pedido inteiro recusado), `400`, exclusão `204` e `404` |
| `04 - Resiliência` | Roteiro manual: derrube o `servico-a`, defina `servicoAForaDoAr=true` e veja `X-Fallback: cache` / `503` e o circuit breaker |
| `05 - Direto nos microsserviços` | Leituras sem passar pelo gateway |
| `06 - Exclusão de itens e logout` | Exclui os itens de teste (`204`, depois `404`) e encerra a sessão (rotação) |

Rode a coleção inteira no Runner, na ordem: as pastas guardam `itemId`, `pedidoId` e os tokens para as seguintes.

## Checklist de Apresentação

1. **Acordar os 3 serviços no Render:** Abra os três endpoints abaixo e aguarde todos responderem `{"status":"UP"}`:
   - https://graocafe-servico-a.onrender.com/actuator/health
   - https://graocafe-servico-b.onrender.com/actuator/health
   - https://graocafe-gateway.onrender.com/actuator/health
2. **Abrir o frontend:** Acesse https://graocafe-microsservicos-frontend.vercel.app no Chrome.
3. **Demonstrar sessão HttpOnly e rotação:** Abra o `F12` **antes** e recarregue a página (`F5`): o cookie é do domínio do gateway (Render), não da Vercel, e o Chrome só o lista para a página depois de ver as requisições com o DevTools aberto. Em **Application** → **Cookies** → domínio do frontend (ou em **Network** → `sessao` → aba **Cookies**), mostre o `graocafe_session` com `HttpOnly`, `Secure` e `SameSite=None` e anote o valor. Entre com seu nome e o PIN do balcão: o valor do cookie muda (rotação). No **Console**, execute `document.cookie` para comprovar que o JavaScript não lê o token.
4. **Persistência no Cardápio (`servico-a`):** Cadastre um item no cardápio e exiba o documento gravado na coleção `cardapio` no MongoDB Atlas.
5. **Validação entre microsserviços (`servico-b` → `servico-a`):** Monte um pedido com mais de um item (use os botões `−`/`+` de cada bebida ou comida), destaque o selo **Confirmado no cardápio** e exiba o documento na coleção `pedidos` no Atlas.
6. **Inspecionar tráfego:** Na aba **Network** (`F12`), mostre as chamadas passando exclusivamente pelo `graocafe-gateway` com envio de `Cookie` e headers de CORS.
7. **Simular queda e fallback:** No painel do Render, abra o `graocafe-servico-a` → **Settings** → **Suspend Service**:
   - Recarregue o cardápio: os itens continuam visíveis via cache com o header `X-Fallback: cache` na aba Network.
   - Tente criar um pedido: o sistema bloqueia a operação e retorna `503 Service Unavailable` sem gravar dados inconsistentes.
   - Repita a tentativa para abrir o **Circuit Breaker** e mostrar a falha imediata.
8. **Recuperação:** Clique em **Resume Service** no `graocafe-servico-a`. Após cerca de 15 segundos, o circuito fecha e a criação de pedidos volta ao normal.
9. **CI/CD:** Mostre a aba **Actions** no GitHub com a esteira verde e os **Deploy Hooks** acionados no Render.
