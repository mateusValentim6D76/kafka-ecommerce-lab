# Post 01  Transactional Outbox Pattern

> Como garantir que **"salvar no banco"** e **"publicar no Kafka"** aconteçam de forma confiável — sem o clássico *dual-write problem*.

##  O problema: dual-write

`repository.save()` e `kafkaTemplate.send()` escrevem em **dois sistemas diferentes**, cada um com seu próprio commit. Não existe transação atômica cobrindo os dois — então sempre há uma janela de inconsistência:

```mermaid
sequenceDiagram
    participant C as Cliente
    participant S as OrderService
    participant DB as Postgres
    participant K as Kafka
    C->>S: POST /orders
    S->>DB: save(order)  commit
    S->>K: send(event)   falha (ou rollback depois)
    Note over DB,K: Pedido existe, evento não (ou vice-versa) → INCONSISTÊNCIA
```

##  A solução: Transactional Outbox

Em vez de publicar direto no Kafka, gravamos o evento numa tabela `outbox_events` **na mesma transação** do pedido. Um processo separado (relay) publica depois.

```mermaid
sequenceDiagram
    participant C as Cliente
    participant S as OrderService
    participant DB as Postgres
    participant R as OutboxRelay
    participant K as Kafka
    C->>S: POST /orders
    rect rgb(220,240,220)
    S->>DB: save(order) + save(outboxEvent)
    Note over S,DB: MESMA transação (atômico)
    end
    R->>DB: poll (FOR UPDATE SKIP LOCKED)
    R->>K: publish + ack
    R->>DB: marca published = true
```

**Resultado:** ou pedido **e** evento são gravados, ou nenhum. O Kafka pode estar fora — o pedido é aceito e o evento é entregue quando o broker volta.

##  Arquitetura

| Componente | Papel |
|---|---|
| `OrderService` | Salva `Order` + `OutboxEvent` na mesma transação |
| `OutboxEvent` | Evento persistido (tabela `outbox_events`) |
| `OutboxRelay` | `@Scheduled` que publica pendentes no Kafka (com `SKIP LOCKED`) |
| `inventory-service` | Consumidor (`@KafkaListener`) que reage ao `OrderPlaced` |

##  Como rodar

```bash
# 1. sobe Kafka + Kafka UI + Postgres
docker compose up -d

# 2. rode os apps (IntelliJ ou maven)
#    - post-01-transactional-outbox  (porta 8081)
#    - inventory-service             (consumidor)

# 3. crie um pedido
curl -X POST "http://localhost:8081/orders" \
  -H "Content-Type: application/json" \
  -d '{"customerId":"cliente-1","totalAmount":150.00}'
```

- Kafka UI: http://localhost:8080
- Veja o evento em `order-events` e o `inventory-service` consumindo.

### Provando a resiliência

```bash
docker compose stop kafka     # derruba o broker
# crie um pedido → ainda funciona (200); evento fica pendente no outbox
docker compose start kafka     # relay publica o atrasado sozinho
```

## Decisões de design (notas de produção)

- **`SELECT ... FOR UPDATE SKIP LOCKED`** no relay → permite múltiplas instâncias sem publicar evento duplicado.
- **At-least-once:** duplicatas são possíveis (falha entre publicar e marcar). Consumidores **devem ser idempotentes**; usamos `orderId` como chave da mensagem.
- **Polling vs CDC:** o relay faz polling (simples, autocontido). Alternativa: **Debezium/CDC** lendo o WAL do Postgres — menos latência, mais infra.

##Stack

Spring Boot 3.3 · Spring for Apache Kafka · Spring Data JPA · PostgreSQL 16 · Apache Kafka 3.8 (KRaft) · Docker Compose