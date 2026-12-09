# 🏦 Ebank MS App

Application bancaire basée sur une **architecture microservices** (Spring Boot / Spring Cloud) avec un **front Angular** et un **agent IA** (Spring AI + MCP) capable de répondre en langage naturel à des questions sur les clients et les comptes bancaires, via le web, Discord ou Telegram.

## 📸 Aperçu

| Liste des comptes (Angular) | Réponse de l'agent IA (`/chat`) |
|:--:|:--:|
| ![Accounts](docs/screenshots/accounts.jpg) | ![EbankBOT](docs/screenshots/ebank-bot.png) |

| Eureka Dashboard | Swagger UI (ebank-service) |
|:--:|:--:|
| ![Eureka](docs/screenshots/eureka.jpg) | ![Swagger](docs/screenshots/swagger.jpg) |

## 🧩 Architecture

![Architecture Ebank MS App](docs/architecture.png)

| Module | Port | Rôle |
|---|---|---|
| `discovery-service` | 8761 | Serveur Eureka (service discovery) |
| `gateway-service` | 8080 | Spring Cloud Gateway (CORS ouvert, routage via Eureka) |
| `customer-service` | 8056 | CRUD clients (JPA + H2), expose ses méthodes comme **outils MCP** |
| `ebank-service` | 8057 | CRUD comptes bancaires (JPA + H2), appelle `customer-service` via **OpenFeign**, expose des **outils MCP** |
| `ebank-bot` | 9002 | Agent IA (`ChatClient` + mémoire de conversation + outils MCP), endpoint `/chat`, bots Discord et Telegram |
| `angular-front` | 4200 | Interface web : liste des comptes et chat avec l'agent |

## 🛠️ Stack technique

- **Back-end** : Java 21, Spring Boot 4.2, Spring Cloud 2026.0 (Eureka, Gateway, OpenFeign, Resilience4j), Spring Data JPA, H2, Lombok, springdoc-openapi
- **IA** : Spring AI 2.0 (OpenAI `gpt-4o-mini`), Model Context Protocol (MCP) client/serveur en *streamable HTTP*
- **Front-end** : Angular 22, Bootstrap 5, ngx-markdown (+ KaTeX) pour le rendu des réponses de l'agent
- **Bots** : Discord, Telegram

## ✅ Prérequis

- JDK 21
- Node.js + npm
- Une clé API OpenAI (pour `ebank-bot`)
- (Optionnel) un token Discord et/ou Telegram

## 🚀 Démarrage

Lancer les services dans cet ordre (chacun dans son terminal) :

```bash
# 1. Service discovery
cd discovery-service && ./mvnw spring-boot:run

# 2. Services métier
cd customer-service && ./mvnw spring-boot:run
cd ebank-service    && ./mvnw spring-boot:run

# 3. Gateway
cd gateway-service  && ./mvnw spring-boot:run

# 4. Agent IA (variables d'environnement requises, voir ci-dessous)
cd ebank-bot        && ./mvnw spring-boot:run

# 5. Front Angular
cd angular-front && npm install && npm start
```

### Variables d'environnement de `ebank-bot`

| Variable | Description |
|---|---|
| `OPENAI_API_KEY` | Clé API OpenAI |
| `CUSTOMER_MCP_URL` | URL du serveur MCP de `customer-service` (défaut : `http://localhost:8056/mcp`) |
| `EBANK_MCP_URL` | URL du serveur MCP de `ebank-service` (défaut : `http://localhost:8057/mcp`) |
| `DISCORD_TOKEN` | Token du bot Discord |
| `TELEGRAM_TOKEN` | Token du bot Telegram |

```bash
export OPENAI_API_KEY=sk-...
export CUSTOMER_MCP_URL=http://localhost:8056/mcp
export EBANK_MCP_URL=http://localhost:8057/mcp
export DISCORD_TOKEN=...
export TELEGRAM_TOKEN=...
```

## 🔗 URLs utiles

| URL | Description |
|---|---|
| http://localhost:4200 | Application Angular (`/accounts`, `/ebank-bot`) |
| http://localhost:8761 | Dashboard Eureka |
| http://localhost:8080/EBANK-SERVICE/accounts | Comptes via la gateway |
| http://localhost:8080/EBANK-BOT/chat?query=Bonjour | Chat avec l'agent via la gateway |
| http://localhost:8056/customers | API clients |
| http://localhost:8057/accounts | API comptes |
| http://localhost:8056/h2-console · http://localhost:8057/h2-console | Consoles H2 |
| http://localhost:8056/swagger-ui.html · http://localhost:8057/swagger-ui.html | Swagger UI |

## 📡 API REST

**customer-service**

| Méthode | Route | Description |
|---|---|---|
| GET | `/customers` | Liste des clients |
| GET | `/customers/{id}` | Client par id |
| POST | `/customers` | Créer un client |

**ebank-service**

| Méthode | Route | Description |
|---|---|---|
| GET | `/accounts` | Liste des comptes |
| GET | `/accounts/{id}` | Compte par id (avec les infos du client) |
| POST | `/accounts` | Créer un compte |

**ebank-bot**

| Méthode | Route | Description |
|---|---|---|
| GET | `/chat?query=...` | Pose une question à l'agent IA |

## 🤖 Agent IA

`EbankAIAgent` utilise un `ChatClient` Spring AI avec :

- un prompt système limitant les réponses au contexte clients / comptes bancaires,
- une mémoire de conversation (`MessageChatMemoryAdvisor`),
- les outils MCP exposés par `customer-service` et `ebank-service` (`@McpTool` : lister, consulter et créer des clients et des comptes).

Le même agent est accessible depuis l'interface web (`/ebank-bot`), Discord et Telegram.

## 🗂️ Données de démonstration

Au démarrage, `customer-service` crée 3 clients (Ahmed, Ali, Mohammed) et `ebank-service` génère 5 comptes par client (`CURRENT-ACCOUNT` ou `SAVING-ACCOUNT`, solde aléatoire). Les bases H2 sont en mémoire : les données sont réinitialisées à chaque redémarrage.

## ⚠️ Limites connues

- Les réponses de l'agent IA n'ont pas pu être démontrées de bout en bout : le compte OpenAI utilisé n'avait plus de crédit (erreur 429). Le démarrage de `ebank-bot`, sa connexion MCP aux deux services, son enregistrement dans Eureka et la connexion du bot Discord ont été vérifiés.
- Le bot Telegram est implémenté mais n'a pas été testé (token indisponible).
  <img width="1877" height="1057" alt="image" src="https://github.com/user-attachments/assets/b8e0df9d-2457-4cf6-b4fc-35f3c5a6dac9" />



## 🙏 Crédits

Les modules `ebank-bot` et `angular-front`, les captures d'écran et ce README sont issus du dépôt d'origine et ont été adaptés (packages `com.example`, ports 8056 / 8057 / 8080, Spring Boot 4.2 / Spring Cloud 2026.0).
