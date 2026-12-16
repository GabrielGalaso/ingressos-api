# 🎟️ API de Venda de Ingressos

API REST para venda de ingressos com assento marcado. O cliente escolhe os assentos, tem 10 minutos para pagar e recebe os ingressos. O ponto central do projeto é garantir que **um assento nunca seja vendido duas vezes**, mesmo com várias pessoas tentando ao mesmo tempo.

![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2-brightgreen)
![MySQL](https://img.shields.io/badge/MySQL-8.4-blue)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED)


## Tecnologias

- **Java 21** e **Spring Boot 4.2** (Web MVC, Data JPA, Validation, Actuator)
- **MySQL 8.4** com migrations em **Flyway**
- **JUnit**, **Mockito** e **Testcontainers**
- **Swagger / OpenAPI** com springdoc
- **Docker** e **Docker Compose**

## Como rodar

Você só precisa do [Docker](https://www.docker.com/products/docker-desktop/).

```bash
git clone https://github.com/GabrielGalaso/ingressos-api.git
cd ingressos-api
docker compose up -d --build
```

A primeira subida pode levar alguns minutos, porque o MySQL cria o banco do zero. Acompanhe com `docker compose ps` até os dois containers aparecerem como `healthy`:

![Containers da API e do MySQL com status healthy](docs/images/docker-healthy.png)

| Endereço | O que é |
|---|---|
| http://localhost:8080/swagger-ui.html | Documentação interativa |
| http://localhost:8080/actuator/health | Saúde da aplicação |

Para parar: `docker compose down`. Para apagar também os dados: `docker compose down -v`.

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

### Regras de negócio

- A reserva aceita só assentos disponíveis, todos do mesmo evento, e o evento precisa ser futuro.
- Cada cliente pode ter no máximo 4 ingressos por evento.
- A reserva não paga em 10 minutos expira sozinha.
- Uma compra confirmada só pode ser cancelada até 48 horas antes do evento.

## Endpoints

| Método | Rota | Descrição |
|---|---|---|
| `POST` | `/locais` | Cadastra um local |
| `GET` | `/locais`, `/locais/{id}` | Lista ou busca locais |
| `POST` | `/eventos` | Cadastra um evento |
| `GET` | `/eventos`, `/eventos/{id}` | Lista ou busca eventos |
| `POST` | `/eventos/{eventoId}/setores` | Cria um setor e gera os assentos dele |
| `GET` | `/eventos/{eventoId}/setores` | Lista os setores do evento |
| `GET` | `/setores/{setorId}/assentos?status=` | Lista os assentos, com filtro opcional |
| `POST` | `/clientes` | Cadastra um cliente |
| `GET` | `/clientes/{id}` | Busca um cliente |
| `GET` | `/clientes/{clienteId}/ingressos` | Lista os ingressos do cliente |
| `POST` | `/reservas` | Reserva de 1 a 4 assentos |
| `GET` | `/reservas/{id}` | Busca uma reserva |
| `POST` | `/reservas/{id}/pagamento` | Paga (simulado) e emite os ingressos |
| `POST` | `/reservas/{id}/cancelamento` | Cancela a reserva |

<details>
<summary><b>Exemplo: reservar dois assentos</b></summary>

`POST /reservas`

```json
{
  "clienteId": 1,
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
| `404` | Recurso não encontrado |
| `409` | Assento indisponível, disputa pelo mesmo assento ou cadastro duplicado |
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



## Testes

São 21 testes: 7 unitários e 14 de integração.

| Comando | O que roda | Precisa do Docker? |
|---|---|---|
| `./mvnw test` | Testes unitários das regras de reserva | Não |
| `./mvnw verify` | Unitários e integração com MySQL real | Sim |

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

## Próximos passos

- [ ] Deploy na AWS (EC2, RDS e S3)
- [ ] Autenticação com JWT
- [ ] CI/CD com GitHub Actions
- [ ] Proteger o limite de 4 ingressos contra requisições simultâneas do mesmo cliente

## Autor

Feito por [Gabriel Galaso](https://github.com/GabrielGalaso).