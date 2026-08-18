# Security Template Resolver

Template Spring Boot pronto para começar qualquer projeto backend que precise de
autenticação via JWT, controle de acesso por papel (role) e proteção automática
contra IDOR (Insecure Direct Object Reference / BOLA) em endpoints multi-tenant
(vários "clientes" isolados na mesma base).

A ideia central: em vez de espalhar `if (recurso.getCliente().getId().equals(usuario.getClienteId()))`
em todo service, esse template resolve isso **no nível do Spring MVC**, através de
`HandlerMethodArgumentResolver`s customizados. Você anota o parâmetro do controller
e o Spring Security cuida do resto antes mesmo do corpo do método rodar.

---

## O que o projeto faz

- **Login/registro com JWT** (`/auth/login`, `/auth/register`) e senha com hash BCrypt.
- **Papéis de acesso** (`ADMIN`, `WRITER`, `GUEST`) verificados por uma anotação simples
  em cima do método do controller: `@RequiresRole(...)`.
- **Resolver de usuário autenticado**: qualquer controller pode pedir
  `@UsuarioAutenticado Usuario usuario` como parâmetro e recebe a entidade `Usuario`
  já decodificada do token, sem precisar consultar o `SecurityContext` na mão.
- **Resolver de IDOR automático**: qualquer entidade que pertença a um `Cliente` pode
  ser protegida com `@ClienteOwnerCheck` — o Spring carrega a entidade pelo `{id}` da
  URL e bloqueia com `403` se ela não pertencer ao mesmo `Cliente` do usuário
  autenticado. Isso é decidido no resolver, antes do controller rodar — nenhum
  service precisa lembrar de checar isso.
- **Banco H2 em memória** já configurado, com dois `Cliente`s de exemplo pré-cadastrados
  (`data.sql`), prontos para registrar usuários e testar tudo localmente sem depender
  de infraestrutura externa.

### Estrutura do pacote `security`

```
com.backend.securitytemplateresolver.security
├── annotation    -> @RequiresRole, @UsuarioAutenticado, @ClienteOwnerCheck
├── config        -> SecurityConfig (filtro JWT, CORS/CSRF, respostas de erro em JSON)
│                     WebMvcConfig (registra o interceptor e os resolvers)
├── controller    -> AuthController (login/register/status), RecursoTesteController (demo)
├── dto           -> records de request/response
├── entity        -> Usuario, Cliente, RecursoTeste, Role, PossuiCliente
├── interceptor   -> RoleCheckInterceptor (aplica @RequiresRole)
├── jwt           -> JwtService (gera/valida token), JwtAuthenticationFilter
├── repository    -> interfaces Spring Data JPA
├── resolver      -> UsuarioAutenticadoArgumentResolver, ClienteOwnerArgumentResolver
└── service       -> AuthService, UsuarioDetailsService
```

---

## Como rodar

Pré-requisitos: JDK 25 (o wrapper do Gradle baixa o resto sozinho).

```bash
./gradlew bootRun
```

A aplicação sobe em `http://localhost:8080`. O H2 já nasce com dois clientes:

| id | denominacao     |
|----|------------------|
| 1  | Cliente Demo A   |
| 2  | Cliente Demo B   |

Console do H2 (sem autenticação, uso local): `http://localhost:8080/h2-console`
JDBC URL: `jdbc:h2:mem:securitytemplateresolver`, usuário `sa`, senha em branco.

Para testar manualmente sem escrever curl na mão, abra `http/requests.http` no
IntelliJ (HTTP Client nativo da IDE) e rode as requisições de cima para baixo — o
arquivo já encadeia os tokens de login automaticamente entre as requisições.

### Endpoints de autenticação

| Método | Rota            | Acesso     | Descrição                                              |
|--------|-----------------|------------|----------------------------------------------------------|
| POST   | `/auth/register`| público    | Cria um `Usuario` vinculado a um `Cliente` existente     |
| POST   | `/auth/login`    | público    | Autentica e devolve o JWT (`Bearer`)                     |
| GET    | `/auth/status`   | autenticado| Decodifica o token e devolve o `Usuario` correspondente  |

Exemplo de registro:

```json
POST /auth/register
{
  "login": "admin1",
  "senha": "senha123",
  "role": "ADMIN",
  "clienteId": 1
}
```

Exemplo de login:

```json
POST /auth/login
{ "login": "admin1", "senha": "senha123" }

-> { "token": "eyJhbGciOi...", "tipo": "Bearer" }
```

`GET /auth/status` com `Authorization: Bearer <token>` devolve:

```json
{ "id": 1, "login": "admin1", "role": "ADMIN", "clienteId": 1, "clienteDenominacao": "Cliente Demo A" }
```

### Endpoints de demonstração (`RecursoTeste`)

`RecursoTesteController` existe só para mostrar as duas anotações funcionando juntas
em uma entidade "comum" (não é a entidade `Usuario`):

- `POST /recursos` — exige `@RequiresRole({ADMIN, WRITER})`.
- `GET /recursos/{id}` — exige `@RequiresRole({ADMIN, WRITER, GUEST})` **e**
  `@ClienteOwnerCheck` no parâmetro: só devolve o recurso se ele pertencer ao mesmo
  `Cliente` de quem está autenticado. Um usuário do Cliente 2 pedindo um recurso do
  Cliente 1 recebe `403`, mesmo tendo um token válido e a role certa.

---

## Como usar as anotações no seu próprio código

**Restringir um endpoint por papel:**

```java
@RequiresRole({Role.ADMIN, Role.WRITER})
@PostMapping("/pedidos")
public ResponseEntity<PedidoDto> criar(...) { ... }
```

**Pegar o usuário autenticado sem tocar no `SecurityContext`:**

```java
@GetMapping("/pedidos/meus")
public List<PedidoDto> meus(@UsuarioAutenticado Usuario usuario) {
    return pedidoRepository.findByCliente(usuario.getCliente());
}
```

**Bloquear IDOR automaticamente em uma entidade sua:**

1. Faça sua entidade implementar `PossuiCliente` (só precisa expor `getCliente()`).
2. Anote o parâmetro do controller com `@ClienteOwnerCheck`:

```java
@GetMapping("/pedidos/{id}")
public PedidoDto buscar(@ClienteOwnerCheck Pedido pedido) {
    return PedidoDto.from(pedido); // se chegou aqui, já foi validado
}
```

Por padrão o resolver procura a variável de path `{id}`; se o seu path usa outro
nome (`{pedidoId}`, por exemplo), passe `@ClienteOwnerCheck(idParam = "pedidoId")`.

---

## Como colocar esse pacote no seu projeto pessoal

O objetivo do template é ser copiado, não usado como dependência. Passo a passo:

1. **Copie a pasta inteira** `src/main/java/.../security` para dentro do pacote base
   do seu projeto (ex.: `com.seuprojeto.security`). Ajuste o `package` de cada
   arquivo se o pacote base for diferente.

2. **Copie as dependências do `build.gradle`**:

   ```groovy
   implementation 'org.springframework.boot:spring-boot-starter-web'
   implementation 'org.springframework.boot:spring-boot-starter-security'
   implementation 'org.springframework.boot:spring-boot-starter-data-jpa'
   implementation 'org.springframework.boot:spring-boot-starter-validation'

   implementation 'io.jsonwebtoken:jjwt-api:0.12.6'
   runtimeOnly 'io.jsonwebtoken:jjwt-impl:0.12.6'
   runtimeOnly 'io.jsonwebtoken:jjwt-jackson:0.12.6'

   // troque pelo driver do seu banco em produção; H2 é só para rodar local/testes
   runtimeOnly 'com.h2database:h2'

   testImplementation 'org.springframework.security:spring-security-test'
   ```

3. **Copie as properties relevantes** do `application.properties` (segredo do JWT,
   tempo de expiração, config do datasource) e gere um segredo novo:

   ```bash
   openssl rand -base64 32
   ```

   ```properties
   security.jwt.secret=<segredo gerado acima>
   security.jwt.expiration-ms=3600000
   ```

4. **Garanta que o pacote `security` fica dentro do pacote-base** da sua aplicação
   (onde está a classe `@SpringBootApplication`) — assim o component scan padrão do
   Spring Boot já pega tudo automaticamente. Se preferir deixar `security` em outro
   lugar, adicione na sua classe principal:

   ```java
   @EntityScan(basePackages = "com.seuprojeto.security.entity")
   @EnableJpaRepositories(basePackages = "com.seuprojeto.security.repository")
   ```

5. **Adapte o domínio ao seu projeto**:
   - Troque os valores do enum `Role` pelos papéis do seu sistema.
   - Se seu projeto não é multi-tenant (não tem o conceito de "Cliente" isolando
     dados), pode remover `Cliente`, `PossuiCliente` e `ClienteOwnerArgumentResolver`
     e ficar só com login/JWT/roles.
   - Se é multi-tenant, basta fazer suas entidades implementarem `PossuiCliente` para
     ganhar a proteção IDOR nos endpoints que usarem `@ClienteOwnerCheck`.

6. **Rode `./gradlew build`** para confirmar que compilou e os testes passam antes
   de seguir adicionando as suas próprias regras de negócio.

---

## Sumário dos testes

40 testes JUnit 5, todos automatizados via `./gradlew test` (usam o mesmo H2 em
memória, sem precisar de nenhum serviço externo).

| Classe                                   | Tipo               | O que cobre                                                                 | Qtd. |
|-------------------------------------------|--------------------|-------------------------------------------------------------------------------|------|
| `JwtServiceTest`                          | Unitário           | Geração/validação de token, expiração, assinatura adulterada, chave errada    | 4    |
| `UsuarioAutenticadoArgumentResolverTest`  | Unitário           | Resolução do usuário a partir do `SecurityContext`, casos sem/anônimo/inexistente | 5 |
| `ClienteOwnerArgumentResolverTest`        | Unitário           | Regra pura de comparação de `Cliente` (o coração do IDOR check)               | 4    |
| `RoleCheckInterceptorTest`                | Unitário           | `@RequiresRole` em método/classe, múltiplas roles, anônimo, sem anotação      | 7    |
| `AuthServiceTest`                         | Unitário (Mockito) | Registro (conflito de login, cliente inexistente, sucesso) e login (credenciais inválidas/válidas) | 5 |
| `AuthControllerIT`                        | Integração (MockMvc)| Os 3 endpoints de auth fim a fim, contra o filtro de segurança real e o H2    | 8    |
| `RecursoTesteControllerIT`                | Integração (MockMvc)| `@RequiresRole` + `@ClienteOwnerCheck` juntos, incluindo o 403 de IDOR entre clientes diferentes | 6 |
| `SecuritytemplateresolverApplicationTests`| Contexto            | Sobe o contexto Spring completo                                              | 1    |

Rodar tudo:

```bash
./gradlew test
```

---

## Observações

- As respostas de erro (`401`/`403`/`404`/`409`) já saem em JSON (`{"erro": "..."}`
  para os erros de segurança, e o formato padrão do Spring Boot para os demais).
- O `ClienteOwnerArgumentResolver` usa `Repositories` do Spring Data para achar o
  repositório certo em tempo de execução — funciona para qualquer entidade nova que
  você criar, sem precisar registrar nada a mais.
- IDs são tratados como `Long` por padrão (é o que todas as entidades do template
  usam). Se sua entidade tiver outro tipo de id, ajuste `convertId(...)` em
  `ClienteOwnerArgumentResolver`.
