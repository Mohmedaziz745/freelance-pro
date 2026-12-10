# FreelanceTN – Plateforme SOA de Gestion de Missions Freelance

Architecture microservices cloud-native démontrant REST, gRPC et SOAP sur Spring Boot 3.

---

## Architecture

```
         Client Web / Postman
                 │
          ┌──────▼───────┐
          │  api-gateway  │  :8080  Spring Cloud Gateway
          └──────┬───────┘
                 │ route /api/v1/**
          ┌──────▼────────────┐
          │  mission-service  │  :8081  REST (PostgreSQL: mission_db)
          └──────┬────────────┘
        ┌────────┴──────────┐
        │ gRPC              │ SOAP (WebServiceTemplate)
  ┌─────▼────────┐   ┌──────▼──────────┐
  │matching-svc  │   │  payment-svc    │
  │  :9090 gRPC  │   │  :8083  SOAP    │
  │  :8082 HTTP  │   │  PostgreSQL:    │
  │ (matching_db)│   │  payment_db     │
  └─────────────┘   └─────────────────┘
        │
  ┌─────▼──────┐
  │ RabbitMQ   │  :5672 / :15672
  │ (bonus)    │  MissionCreated event
  └────────────┘
```

### Services

| Service          | Style    | Port  | Base de données  | Ressource métier          |
|------------------|----------|-------|-----------------|---------------------------|
| api-gateway      | Gateway  | 8080  | aucune          | routage `/api/v1/**`      |
| mission-service  | REST     | 8081  | mission_db      | Client, Mission, Proposition |
| matching-service | gRPC     | 9090  | matching_db     | Freelancer                |
| payment-service  | SOAP     | 8083  | payment_db      | Paiement                  |

---

## Prérequis

- Docker ≥ 24.x
- Docker Compose v2
- (Optionnel pour tests manuels) : `grpcurl`, `curl`, Postman

---

## Démarrage

```bash
# Cloner le dépôt
git clone https://github.com/<org>/freelance-tn.git
cd freelance-tn

# Copier et adapter la configuration
cp .env.example .env

# Démarrer tous les services en une commande
docker compose up
```

La première exécution compile les images (environ 5-10 minutes).

Pour les exécutions suivantes :
```bash
docker compose up --build   # rebuild
docker compose up -d        # mode détaché
```

---

## URLs et Ports

| URL                                              | Description                      |
|--------------------------------------------------|----------------------------------|
| http://localhost:8080                            | API Gateway                      |
| http://localhost:8081/api/v1/swagger-ui.html     | Swagger UI (mission-service)     |
| http://localhost:8081/api/v1/api-docs            | OpenAPI JSON                     |
| http://localhost:8083/ws/payment.wsdl            | WSDL du payment-service          |
| http://localhost:8081/actuator/health            | Santé mission-service            |
| http://localhost:8082/actuator/health            | Santé matching-service           |
| http://localhost:8083/actuator/health            | Santé payment-service            |
| http://localhost:15672                           | RabbitMQ Management (bonus)      |

---

## Scénario de démonstration

### 1. Créer un client
```bash
curl -s -X POST http://localhost:8080/api/v1/clients \
  -H 'Content-Type: application/json' \
  -d '{"name":"Acme Corp","email":"acme@corp.tn","company":"Acme"}' | jq .
```

### 2. Enregistrer un freelancer (REST → gRPC)
```bash
curl -s -X POST http://localhost:8080/api/v1/freelancers \
  -H 'Content-Type: application/json' \
  -d '{"name":"Ahmed Dev","email":"ahmed@dev.tn","skills":["Java","Spring Boot","Docker"]}' | jq .
```

### 3. Publier une mission (déclenche appel gRPC vers matching-service)
```bash
curl -s -X POST http://localhost:8080/api/v1/missions \
  -H 'Content-Type: application/json' \
  -d '{
    "title":"Développeur Java Senior",
    "description":"Mission 6 mois Spring Boot",
    "budget":12000.000,
    "clientId":"<CLIENT_ID>",
    "requiredSkills":["Java","Spring Boot","Docker"]
  }' | jq .
```
Observer dans les logs : `[gRPC] Calling MatchFreelancers` + `[RabbitMQ] Published MissionCreated`

### 4. Voir le streaming gRPC
```bash
cd postman && bash grpcurl.sh
```

### 5. Soumettre une proposition
```bash
curl -s -X POST http://localhost:8080/api/v1/missions/<MISSION_ID>/propositions \
  -H 'Content-Type: application/json' \
  -d '{"freelancerId":"<FREELANCER_ID>","freelancerName":"Ahmed Dev","amount":10000.000}' | jq .
```

### 6. Accepter → déclenche SOAP vers payment-service
```bash
curl -s -X PATCH http://localhost:8080/api/v1/propositions/<PROPOSITION_ID> \
  -H 'Content-Type: application/json' \
  -d '{"status":"ACCEPTED","payerRib":"12345678901234567890"}' | jq .
```
Observer : `[SOAP] InitiatePayment` dans les logs.

### 7. Vérifier le WSDL
```
GET http://localhost:8083/ws/payment.wsdl
```

### 8. Provoquer un SOAP Fault (RIB invalide)
```bash
curl -s -X POST http://localhost:8083/ws \
  -H 'Content-Type: text/xml' \
  -d '<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/"
       xmlns:pay="http://freelance.tn/payment/v1">
    <soapenv:Body>
      <pay:InitiatePaymentRequest>
        <pay:missionId>test</pay:missionId>
        <pay:propositionId>test</pay:propositionId>
        <pay:amount>100.000</pay:amount>
        <pay:currency>TND</pay:currency>
        <pay:payerRib>INVALID</pay:payerRib>
        <pay:payeeRib>09876543210987654321</pay:payeeRib>
      </pay:InitiatePaymentRequest>
    </soapenv:Body>
  </soapenv:Envelope>'
```

### 9. Démo circuit breaker
```bash
# Couper le payment-service
docker stop payment-service

# Accepter une proposition → réponse 200 avec paymentStatus=PAYMENT_PENDING
curl -s -X PATCH http://localhost:8080/api/v1/propositions/<PROPOSITION_ID> \
  -H 'Content-Type: application/json' \
  -d '{"status":"ACCEPTED","payerRib":"12345678901234567890"}' | jq .paymentStatus
# → "PAYMENT_PENDING"

# Remettre le service
docker start payment-service
# Le scheduler (2 min) retentera automatiquement le paiement
```

---

## Tests

```bash
# Tous les tests unitaires et d'intégration
cd matching-service  && mvn test
cd ../payment-service && mvn test
cd ../mission-service && mvn test
```

---

## Structure du dépôt

```
freelance-tn/
├── docker-compose.yml
├── .env.example
├── README.md
├── contracts/
│   ├── matching.proto      (contrat gRPC versionné)
│   ├── payment.xsd         (XSD contract-first SOAP)
├── api-gateway/
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/
├── mission-service/        (REST + appels gRPC + SOAP)
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/
├── matching-service/       (gRPC server)
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/
├── payment-service/        (SOAP server, contract-first)
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/
└── postman/
    ├── FreelanceTN.postman_collection.json
    └── grpcurl.sh
```

---

## Interface web (FreelanceTN)

```bash
docker compose up --build -d      # démarre aussi le service `frontend`
```

Ouvrir **http://localhost:3000** : accueil avec icônes, missions, freelancers, publication de mission
(matching gRPC immédiat), propositions avec acceptation (paiement SOAP) et page *Status* (santé des services en direct).
L'interface appelle les mêmes routes que Postman (`/api/v1/**` et `/ws` via l'api-gateway) : aucune modification d'architecture.

### Tableau de bord dans Postman

Importer `postman/FreelanceTN.postman_collection.json`, exécuter les dossiers 1 à 4, puis le dossier
**7 - Dashboard (UI in Postman)** : *Send* puis onglet **Visualize** de la réponse.
