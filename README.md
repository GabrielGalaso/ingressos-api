# 🎟️ API de Venda de Ingressos

API REST para venda de ingressos com assento marcado. O cliente faz login, escolhe os assentos, tem 10 minutos para pagar e recebe os ingressos, que podem ser baixados em PDF com QR code. O ponto central do projeto é garantir que **um assento nunca seja vendido duas vezes**, mesmo com várias pessoas tentando ao mesmo tempo.

A API foi publicada na **AWS** (EC2, RDS, S3, SQS, ECR e CloudWatch), com deploy automático pelo GitHub Actions. Veja [Deploy na AWS](#deploy-na-aws).

![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2-brightgreen)
![MySQL](https://img.shields.io/badge/MySQL-8.4-blue)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED)
![AWS](https://img.shields.io/badge/AWS-EC2%20%7C%20RDS%20%7C%20S3-FF9900)
[![CI/CD](https://github.com/GabrielGalaso/ingressos-api/actions/workflows/ci.yml/badge.svg)](https://github.com/GabrielGalaso/ingressos-api/actions/workflows/ci.yml)


## Tecnologias

- **Java 21** e **Spring Boot 4.2** (Web MVC, Data JPA, Validation, Actuator)
- **Spring Security** com **JWT** (resource server) e senhas em **BCrypt**
- **MySQL 8.4** com migrations em **Flyway**
- **JUnit**, **Mockito** e **Testcontainers**
- **Swagger / OpenAPI** com springdoc
- **Docker** e **Docker Compose**
- **GitHub Actions** para CI/CD: testes a cada push e pull request, e deploy automático na AWS a cada push na `main`
- **AWS**: EC2, RDS, S3, SQS, ECR, IAM, CloudWatch (logs e alarmes), SNS e Systems Manager (Parameter Store, Session Manager e Run Command)
- **OpenPDF** e **ZXing** para o ingresso em PDF com QR code

## Como rodar

Você só precisa do [Docker](https://www.docker.com/products/docker-desktop/).

```bash
git clone https://github.com/GabrielGalaso/ingressos-api.git
cd ingressos-api
docker compose up -d --build
```

A primeira subida pode levar alguns minutos, porque o MySQL cria o banco do zero. Acompanhe com `docker compose ps` até os dois containers aparecerem como `healthy`.


| Endereço | O que é |
|---|---|
| http://localhost:8080/swagger-ui.html | Documentação interativa |
| http://localhost:8080/actuator/health | Saúde da aplicação |

Para parar: `docker compose down`. Para apagar também os dados: `docker compose down -v`.

Localmente, a API cria um administrador na primeira subida: `admin@ingressos.local` / `admin12345` (definido no `docker-compose.yml`).

**Para testar no Swagger:** faça login em `POST /auth/login`, copie o `token`, clique em **Authorize** e cole. As rotas com cadeado passam a mandar o token.

## Autenticação

```mermaid
sequenceDiagram
    participant C as Cliente
    participant A as API
    C->>A: POST /auth/login (e-mail e senha)
    A->>A: confere a senha com BCrypt
    A-->>C: token JWT (vale 1 hora)
    C->>A: POST /reservas + Authorization: Bearer <token>
    A->>A: confere a assinatura e lê o id e o perfil do token
    A-->>C: 201 Created
```

- A senha é guardada só como hash **BCrypt**.
- O token é assinado com **HS256**. Ele carrega o id do cliente (`sub`), o nome, o perfil (`roles`) e a validade.
- A API é **stateless**: não guarda sessão, e cada requisição traz o próprio token.
- O id do cliente sai do **token**, nunca do corpo da requisição. Ninguém consegue reservar em nome de outra pessoa.

| Perfil | Pode |
|---|---|
| Sem login | Cadastrar-se, fazer login e consultar locais, eventos, setores e assentos |
| `CLIENTE` | Reservar, pagar, cancelar e ver **os próprios** ingressos, reservas e PDFs |
| `ADMIN` | Cadastrar locais, eventos e setores, e consultar qualquer cliente |

A proteção tem duas camadas: o **Spring Security** confere se o perfil pode usar a rota, e o **service** confere se a reserva ou o ingresso pertence a quem está logado.

## Fluxo de uma compra

```mermaid
stateDiagram-v2
    [*] --> PENDENTE: reserva os assentos
    PENDENTE --> CONFIRMADA: paga em até 10 min
    PENDENTE --> EXPIRADA: prazo acabou
    PENDENTE --> CANCELADA: cliente cancela
    CONFIRMADA --> CANCELADA: até 48h antes do evento
```

Quando a reserva expira ou é cancelada, os assentos voltam a ficar disponíveis.

### PDF em segundo plano com SQS

O pagamento não espera o PDF ficar pronto. Ele confirma a compra, e o PDF é gerado depois, por uma fila:

```mermaid
flowchart LR
    P[POST /reservas/id/pagamento] -->|depois do commit| F[(SQS: ingressos-pdf)]
    F -->|long polling| C[Consumidor na API]
    C -->|gera PDF + QR code| S3[(S3)]
    C -.->|falhou 3 vezes| D[(DLQ: ingressos-pdf-dlq)]
    U[GET /ingressos/codigo/pdf] -->|link de 10 min| S3
```

- O pagamento responde rápido, e uma falha no S3 não desfaz a compra.
- Se a geração falhar, a mensagem volta para a fila e é tentada de novo. Depois de 3 falhas, ela vai para a **DLQ** (fila de erro), para análise.
- Enquanto o PDF não fica pronto, `GET /ingressos/{codigo}/pdf` responde `409`. A lista de ingressos mostra `pdfDisponivel`.
- Localmente a fila fica desligada (`SQS_HABILITADO=false`).

### Regras de negócio

- A reserva aceita só assentos disponíveis, todos do mesmo evento, e o evento precisa ser futuro.
- Cada cliente pode ter no máximo 4 ingressos por evento.
- A reserva não paga em 10 minutos expira sozinha.
- Uma compra confirmada só pode ser cancelada até 48 horas antes do evento.

## Endpoints

| Método | Rota | Acesso | Descrição |
|---|---|---|---|
| `POST` | `/auth/login` | Público | Faz login e devolve o token |
| `GET` | `/auth/eu` | Logado | Mostra quem está logado |
| `POST` | `/clientes` | Público | Cadastra um cliente (com senha) |
| `GET` | `/clientes/{id}` | Dono ou ADMIN | Busca um cliente |
| `GET` | `/clientes/{clienteId}/ingressos` | Dono ou ADMIN | Lista os ingressos do cliente |
| `POST` | `/locais` | ADMIN | Cadastra um local |
| `GET` | `/locais`, `/locais/{id}` | Público | Lista ou busca locais |
| `POST` | `/eventos` | ADMIN | Cadastra um evento |
| `GET` | `/eventos`, `/eventos/{id}` | Público | Lista ou busca eventos |
| `POST` | `/eventos/{eventoId}/setores` | ADMIN | Cria um setor e gera os assentos dele |
| `GET` | `/eventos/{eventoId}/setores` | Público | Lista os setores do evento |
| `GET` | `/setores/{setorId}/assentos?status=` | Público | Lista os assentos, com filtro opcional |
| `POST` | `/reservas` | CLIENTE | Reserva de 1 a 4 assentos |
| `GET` | `/reservas/{id}` | CLIENTE (dono) | Busca uma reserva |
| `POST` | `/reservas/{id}/pagamento` | CLIENTE (dono) | Paga (simulado) e emite os ingressos |
| `POST` | `/reservas/{id}/cancelamento` | CLIENTE (dono) | Cancela a reserva |
| `GET` | `/ingressos/{codigo}/pdf` | CLIENTE (dono) | Devolve um link de 10 minutos para o PDF com QR code (gerado em segundo plano) |

<details>
<summary><b>Exemplo: reservar dois assentos</b></summary>

`POST /reservas` com o cabeçalho `Authorization: Bearer <token>`. O cliente é quem está logado:

```json
{
  "assentoIds": [1, 2]
}
```

Resposta `201 Created`:

```json
{
  "id": 1,
  "evento": "Show de Rock",
  "status": "PENDENTE",
  "valorTotal": 300.00,
  "expiraEm": "2026-12-16T12:47:00",
  "assentos": [
    { "id": 1, "codigo": "A1", "status": "RESERVADO" },
    { "id": 2, "codigo": "A2", "status": "RESERVADO" }
  ]
}
```

</details>

### Erros

Todo erro tratado pela API segue o mesmo formato:

```json
{
  "status": 409,
  "mensagem": "Um ou mais assentos acabaram de ser reservados por outra pessoa, tente novamente",
  "erros": []
}
```

| Status | Quando acontece |
|---|---|
| `400` | Dados inválidos (a lista `erros` mostra cada campo) |
| `401` | Sem token, token inválido ou expirado, ou e-mail e senha errados |
| `403` | Logado, mas sem permissão (perfil errado ou recurso de outro cliente) |
| `404` | Recurso não encontrado |
| `409` | Assento indisponível, disputa pelo mesmo assento, cadastro duplicado ou PDF ainda em geração |
| `422` | Regra de negócio violada |

## Modelo de dados

```mermaid
erDiagram
    LOCAIS ||--o{ EVENTOS : recebe
    EVENTOS ||--o{ SETORES : tem
    SETORES ||--o{ ASSENTOS : tem
    CLIENTES ||--o{ RESERVAS : faz
    EVENTOS ||--o{ RESERVAS : recebe
    RESERVAS }o--o{ ASSENTOS : inclui
    RESERVAS ||--o{ INGRESSOS : gera
    ASSENTOS ||--o{ INGRESSOS : identifica
```

## Como a venda dupla é evitada

Duas pessoas podem ver o mesmo assento disponível no mesmo instante. Para resolver isso, o assento usa **lock otimista** (`@Version`):

1. As duas requisições leem o assento na versão 0.
2. A primeira grava a reserva e a versão passa para 1.
3. A segunda tenta gravar com a versão 0, o banco não encontra essa linha e a transação inteira é desfeita.
4. Uma recebe `201` e a outra recebe `409`.

Um teste automatizado dispara duas requisições HTTP simultâneas, repete a disputa 10 vezes e confere que sobra exatamente uma reserva no banco:



## Deploy na AWS

```mermaid
flowchart LR
    GH[GitHub Actions] -->|docker push| ECR
    GH -->|SSM Run Command| EC2
    U[Navegador ou Swagger] -->|HTTP 8080| EC2
    U -.->|link temporário| S3
    subgraph AWS["AWS (us-east-2)"]
        ECR[(ECR: imagem Docker)]
        EC2[EC2: container da API]
        RDS[(RDS MySQL: privado)]
        S3[(S3: PDFs privados)]
        SQS[(SQS: fila de PDFs + DLQ)]
        SSM[Parameter Store: segredos]
        CW[CloudWatch: logs e alarmes]
    end
    ECR -->|docker pull| EC2
    EC2 -->|3306| RDS
    EC2 -->|IAM Role| S3
    EC2 -->|IAM Role| SQS
    EC2 -->|IAM Role| SSM
    EC2 -->|logs do container| CW
    CW -->|SNS| E[E-mail]
```

| Serviço | Uso no projeto |
|---|---|
| **ECR** | Guarda as imagens Docker versionadas (`v1` a `v4`) |
| **EC2** | Amazon Linux 2023 com Docker, rodando o container da API |
| **RDS** | MySQL 8.4 gerenciado, criptografado e sem acesso público |
| **S3** | Bucket privado com os PDFs dos ingressos |
| **SQS** | Fila `ingressos-pdf` para gerar os PDFs em segundo plano, com a fila de erro `ingressos-pdf-dlq` |
| **Parameter Store** | Endereço e senha do banco, chave de assinatura do JWT e credenciais do admin, fora do código e da imagem |
| **CloudWatch** | Recebe os logs do container (driver `awslogs`, 7 dias) e tem dois alarmes: `ERROR` nos logs e mensagem na DLQ |
| **SNS** | Manda o e-mail quando um alarme dispara |
| **IAM Role** | Dá à EC2 permissão para baixar a imagem, ler os parâmetros, usar a fila, gravar no S3 e enviar logs, sem access key |
| **IAM User** | `github-actions-ingressos`, usado só pelo GitHub Actions: envia a imagem ao ECR e manda a EC2 rodar o deploy |
| **Session Manager** | Terminal na EC2 pelo navegador, sem porta 22 aberta |

**Segurança**

- O banco só aceita conexões do Security Group da aplicação.
- Mesmo com login, a porta da API continua liberada só para o meu IP, porque é um projeto de demonstração.
- O bucket bloqueia acesso público. O PDF é entregue por um **link assinado** que expira em 10 minutos.
- A role da EC2 só lê e grava na pasta `ingressos/` do bucket e só usa a fila `ingressos-pdf` (menor privilégio).
- A chave que assina os tokens fica no Parameter Store. Um token gerado em outro ambiente é recusado.

**Como é feito o deploy (CI/CD)**

```mermaid
flowchart LR
    P[git push na main] --> T[Job testes: unitários + integração]
    T -->|passou| B[Job deploy: build e push da imagem sha-xxxxxxx]
    B --> L{EC2 ligada?}
    L -->|não| A[Aviso no workflow, sem falhar]
    L -->|sim| R[SSM Run Command: deploy.sh]
    R --> H[Espera /actuator/health responder]
```

1. Um push na `main` roda os testes. Se passarem, o job de deploy gera a imagem e envia ao ECR com a tag do commit (`sha-1a2b3c4`).
2. O GitHub Actions manda a EC2 rodar o `deploy.sh` pelo **SSM Run Command**, sem SSH e sem abrir porta.
3. Na EC2, o script busca os segredos no Parameter Store, baixa a imagem, sobe o container e espera o `/actuator/health` responder. Se a API não subir, o job fica vermelho.
4. O Flyway aplica as migrations novas no RDS, e o admin é criado na primeira subida.

O GitHub entra na AWS com a chave de um **usuário IAM de permissão mínima**, guardada nos *Secrets* do repositório. O ideal seria **OIDC** (sem chave fixa), mas o tipo da minha conta AWS não permite criar o provedor de identidade.

Para economizar créditos, a EC2 e o RDS ficam desligados quando não estou usando, então a API não fica no ar o tempo todo.

## Testes

São 50 testes: 28 unitários e 22 de integração. O **GitHub Actions** roda todos a cada push e em cada pull request.

| Comando | O que roda | Precisa do Docker? |
|---|---|---|
| `./mvnw test` | Testes unitários: regras de reserva, login, token, admin, PDF e fila | Não |
| `./mvnw verify` | Unitários e integração com MySQL real (inclui segurança e concorrência por HTTP) | Sim |

No Windows, use `.\mvnw.cmd`. Para rodar os testes é preciso ter o Java 21 instalado.

## Decisões do projeto

| Decisão | Por quê |
|---|---|
| Lock otimista em vez de pessimista | A disputa pelo mesmo assento é exceção. Não vale travar linhas do banco em toda reserva |
| Flyway com `ddl-auto=validate` | O `update` do Hibernate escondeu um erro em uma constraint. Agora o schema é versionado e um SQL inválido impede a aplicação de subir |
| Testcontainers em vez de H2 | Os testes usam o mesmo MySQL da aplicação, com as mesmas constraints e migrations |
| Testes `*Test` e `*IT` separados | O build da imagem roda os unitários, que não dependem de Docker. Os de integração ficam no `verify` |
| Valor gravado na reserva e no ingresso | Se o preço do setor mudar, as compras antigas mantêm o valor pago |
| DTOs separados das entidades | O CPF, por exemplo, nunca aparece nas respostas |
| Link assinado do S3 em vez de bucket público | O ingresso de um cliente não pode ser baixado por quem adivinhar o endereço |
| PDF gerado em memória | O container não depende de disco local, que é descartável |
| IAM Role em vez de access key | Não existe chave fixa para vazar. As credenciais são temporárias e renovadas pela AWS |
| Senha no Parameter Store | A senha não fica no GitHub, na imagem nem no script de deploy |
| JWT stateless em vez de sessão | A API não guarda estado. Qualquer instância consegue validar o token |
| Id do cliente lido do token | Antes ele vinha no corpo da reserva, e dava para reservar em nome de outra pessoa |
| Mesma mensagem para e-mail inexistente e senha errada | Não revela quais e-mails têm conta |
| Rotas fechadas por padrão (`anyRequest().authenticated()`) | Uma rota nova nasce protegida, mesmo se alguém esquecer de configurá-la |
| PDF por fila (SQS) em vez de na requisição | O pagamento não depende do S3 e responde rápido. Uma falha vira nova tentativa, não erro para o cliente |
| Mensagem enviada só depois do commit (`@TransactionalEventListener`) | O consumidor nunca recebe o código de um ingresso que ainda não está no banco |
| Mensagem apagada só depois do PDF salvo, com DLQ | Nada se perde: o que falha volta para a fila, e o que falha sempre fica guardado na DLQ |
| Logs pelo driver `awslogs` do Docker | Os logs saem da EC2 sem nenhuma mudança na aplicação |
| Deploy por SSM Run Command | O GitHub Actions não precisa de SSH nem de porta aberta na EC2 |
| Imagem com a tag do commit (`sha-xxxxxxx`) | Cada versão no ar aponta para um commit exato, e dá para voltar com `deploy.sh sha-anterior` |
| Usuário IAM com permissão mínima em vez de OIDC | A conta bloqueia o OIDC. A chave só envia imagem para um repositório e roda comando em uma EC2 |

## Próximos passos

- [x] Deploy na AWS (EC2, RDS, S3 e ECR)
- [x] Ingresso em PDF com QR code
- [x] Autenticação com JWT e perfis ADMIN e CLIENTE
- [x] CI com GitHub Actions
- [x] Deploy automático (CD) com GitHub Actions
- [x] Geração do PDF em segundo plano com SQS
- [x] Logs e alarmes no CloudWatch
- [ ] Trocar a chave do GitHub Actions por OIDC, numa conta que permita
- [ ] Health check externo (hoje o alarme pega erros nos logs, mas não uma API que caiu sem registrar nada)
- [ ] Proteger o limite de 4 ingressos contra requisições simultâneas do mesmo cliente

## Autor

Feito por [Gabriel Galaso](https://github.com/GabrielGalaso).