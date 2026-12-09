# 🏦 Ebank MS App

Application bancaire basée sur une **architecture microservices** (Spring Boot / Spring Cloud) : gestion de clients et de comptes bancaires, communication inter-services avec **OpenFeign**, tolérance aux pannes avec **Resilience4J**, et un **agent IA** (Spring AI + **MCP**) qui répond en langage naturel aux questions sur les clients et les comptes, via une API REST, **Discord** et **Telegram**. Un front **Angular** complète l'ensemble.

> Dépôt : <https://github.com/asalomni/Projet2>

## 📋 Cahier des charges et réalisation

| Travail demandé | Réalisation |
|---|---|
| Développer le service **Customer-Service** | Module `customer-service` : API REST `/customers`, JPA + H2 |
| Développer le service **EBank-Service** | Module `ebank-service` : API REST `/accounts`, JPA + H2 |
| Communication entre les deux services avec **OpenFeign** | `CustomerRestClient` (`@FeignClient`) : `ebank-service` récupère le client d'un compte auprès de `customer-service` |
| **Fault tolerance** avec Circuit Breaker : **Resilience4J** | `@CircuitBreaker` sur le client Feign, avec méthode de repli (*fallback*) |
| Développer la **gateway** | Module `gateway-service` : Spring Cloud Gateway, routes statiques et dynamiques, CORS |
| Développer le **Discovery Service** | Module `discovery-service` : serveur Eureka |
| Tester les services avec **Postman** et **Swagger UI** | Voir la section [Tests réalisés](#-tests-réalisés) |
| Développer l'**agent IA** basé sur **Spring AI** | Module `ebank-bot` : `EbankAIAgent` (`ChatClient`, mémoire de conversation) |
| Exposer les fonctionnalités des micro-services via **MCP** | Méthodes annotées `@McpTool` dans `customer-service` et `ebank-service` |
| Tester les micro-services via un **client MCP** | MCP Inspector (voir [MCP](#-mcp--model-context-protocol)) |
| Connecter le **chatbot** aux micro-services avec MCP | `ebank-bot` est client MCP des deux services |
| Tester le chatbot avec un **client REST** | `GET /chat?query=...` |
| Tester le chatbot avec un client **Telegram** | `TelegramBot` (voir [Discord et Telegram](#-discord-et-telegram)) |
| Tester le chatbot avec un client **Discord** | `DiscordBot` (voir [Discord et Telegram](#-discord-et-telegram)) |

## 🧩 Architecture

```mermaid
flowchart TD
    FRONT["angular-front<br/>:4200"] -->|HTTP| GW["gateway-service<br/>:8080"]
    POSTMAN["Postman / Swagger UI"] -->|HTTP| GW
    GW --> CUST["customer-service<br/>:8056<br/>JPA + H2 · serveur MCP"]
    GW --> EBANK["ebank-service<br/>:8057<br/>JPA + H2 · serveur MCP"]
    GW --> BOT["ebank-bot<br/>:9002<br/>Spring AI · client MCP · /chat"]
    EBANK -->|OpenFeign + Resilience4J| CUST
    BOT -->|MCP streamable HTTP| CUST
    BOT -->|MCP streamable HTTP| EBANK
    BOT --> OPENAI(("OpenAI"))
    BOT --> DISCORD(("Discord"))
    BOT --> TELEGRAM(("Telegram"))
    EUREKA[("discovery-service<br/>Eureka :8761")]
    GW -.-> EUREKA
    CUST -.-> EUREKA
    EBANK -.-> EUREKA
    BOT -.-> EUREKA
```

| Module | Port | Rôle |
|---|---|---|
| `discovery-service` | 8761 | Serveur Eureka (découverte de services) |
| `gateway-service` | 8080 | Spring Cloud Gateway : routes statiques (`/customers`, `/accounts`) et dynamiques (`/NOM-DU-SERVICE/...`), CORS ouvert |
| `customer-service` | 8056 | CRUD clients (JPA + H2), expose ses méthodes comme **outils MCP** |
| `ebank-service` | 8057 | CRUD comptes bancaires (JPA + H2), appelle `customer-service` via **OpenFeign** (avec Circuit Breaker), expose des **outils MCP** |
| `ebank-bot` | 9002 | Agent IA (`ChatClient` + mémoire + outils MCP), endpoint `/chat`, bots Discord et Telegram |
| `angular-front` | 4200 | Interface web : liste des comptes et chat avec l'agent |

## 🛠️ Stack technique

- **Back-end** : Java 21, Spring Boot 4.2, Spring Cloud 2026.0 (Eureka, Gateway, OpenFeign), Resilience4J, Spring Data JPA, H2, Lombok, springdoc-openapi (Swagger UI)
- **IA** : Spring AI 2.0 (OpenAI `gpt-4o-mini`), Model Context Protocol (MCP) client / serveur en *streamable HTTP*
- **Front-end** : Angular 22, Bootstrap 5, ngx-markdown
- **Bots** : Discord (JDA), Telegram (TelegramBots)
- **Outils de test** : Postman, Swagger UI, MCP Inspector

## ✅ Prérequis

- JDK 21 ou supérieur
- Node.js + npm (pour `angular-front` et MCP Inspector)
- Une clé API OpenAI **avec du crédit** (pour `ebank-bot`)
- *(Optionnel)* un token de bot Discord et/ou Telegram
- Postman (pour rejouer la collection fournie dans `postman/`)

## 🚀 Démarrage

```powershell
git clone https://github.com/asalomni/Projet2.git
cd Projet2
```

### Option 1 : script de lancement (Windows PowerShell)

```powershell
$env:OPENAI_API_KEY="votre-cle-openai"
powershell -ExecutionPolicy Bypass -File .\start-all.ps1
```

Le script ouvre une fenêtre par service et attend que chaque port soit prêt avant de lancer le suivant.

### Option 2 : manuellement, un terminal par service, dans cet ordre

```powershell
cd discovery-service; .\mvnw.cmd spring-boot:run "-Dmaven.test.skip=true"
cd customer-service;  .\mvnw.cmd spring-boot:run "-Dmaven.test.skip=true"
cd ebank-service;     .\mvnw.cmd spring-boot:run "-Dmaven.test.skip=true"
cd gateway-service;   .\mvnw.cmd spring-boot:run "-Dmaven.test.skip=true"
cd ebank-bot;         .\mvnw.cmd spring-boot:run "-Dmaven.test.skip=true"
cd angular-front;     npm install; npm start
```

Sous Linux / macOS : remplacer `.\mvnw.cmd` par `./mvnw`.

> `customer-service` doit démarrer **avant** `ebank-service`, qui lui demande des clients au démarrage pour générer les comptes de démonstration.

### Variables d'environnement de `ebank-bot`

| Variable | Description | Valeur par défaut |
|---|---|---|
| `OPENAI_API_KEY` | Clé API OpenAI (**obligatoire**) | — |
| `CUSTOMER_MCP_URL` | Serveur MCP de `customer-service` | `http://localhost:8056/mcp` |
| `EBANK_MCP_URL` | Serveur MCP de `ebank-service` | `http://localhost:8057/mcp` |
| `DISCORD_ENABLED` | Active le bot Discord | `false` |
| `DISCORD_TOKEN` | Token du bot Discord | — |
| `TELEGRAM_ENABLED` | Active le bot Telegram | `false` |
| `TELEGRAM_TOKEN` | Token du bot Telegram (BotFather) | — |
| `TELEGRAM_USERNAME` | Nom d'utilisateur du bot Telegram, sans `@` | — |

⚠️ Ne jamais écrire de clé ou de token dans un fichier versionné : les définir uniquement comme variables d'environnement.

## 🔗 URLs utiles

| URL | Description |
|---|---|
| <http://localhost:8761> | Dashboard Eureka |
| <http://localhost:8080/customers> | Clients via la gateway (route statique) |
| <http://localhost:8080/accounts> | Comptes via la gateway (route statique) |
| <http://localhost:8080/EBANK-SERVICE/accounts> | Comptes via la gateway (route dynamique Eureka) |
| <http://localhost:8080/EBANK-BOT/chat?query=Bonjour> | Chat avec l'agent via la gateway |
| <http://localhost:9002/chat?query=Bonjour> | Chat avec l'agent (accès direct) |
| <http://localhost:8056/swagger-ui.html> · <http://localhost:8057/swagger-ui.html> | Swagger UI |
| <http://localhost:8056/h2-console> · <http://localhost:8057/h2-console> | Consoles H2 |
| <http://localhost:4200> | Application Angular |

## 📡 API REST

**customer-service** (via la gateway : `http://localhost:8080`)

| Méthode | Route | Description |
|---|---|---|
| GET | `/customers` | Liste des clients |
| GET | `/customers/{id}` | Client par id |
| POST | `/customers` | Créer un client |

**ebank-service** (via la gateway : `http://localhost:8080`)

| Méthode | Route | Description |
|---|---|---|
| GET | `/accounts` | Liste des comptes |
| GET | `/accounts/{id}` | Compte par id, avec les informations du client (appel **OpenFeign**) |
| POST | `/accounts` | Créer un compte |

**ebank-bot**

| Méthode | Route | Description |
|---|---|---|
| GET | `/chat?query=...` | Pose une question à l'agent IA |

Exemples de corps de requête :

```json
POST /customers
{ "name": "Test User", "email": "test@mail.com" }
```

```json
POST /accounts
{ "type": "CURRENT-ACCOUNT", "balance": 1000, "customerId": 1 }
```

Une collection Postman prête à l'emploi est fournie : [`postman/ebank-ms-app.postman_collection.json`](postman/ebank-ms-app.postman_collection.json) (Postman → *Import*).

## 🧪 Tests réalisés

### Discovery Service : Eureka

Les services s'enregistrent automatiquement dans Eureka.

![Dashboard Eureka](docs/screenshots/eureka-dashboard.png)

### Postman : service clients via la gateway

| `GET /customers` | `POST /customers` |
|:--:|:--:|
| ![GET customers](docs/screenshots/postman-get-customers.png) | ![POST customer](docs/screenshots/postman-post-customer.png) |

### Postman : service comptes via la gateway

`GET /accounts` retourne les comptes générés au démarrage (le champ `customer` n'est renseigné que pour `GET /accounts/{id}`).

![GET accounts](docs/screenshots/postman-get-accounts.png)

### Gateway : routes statique et dynamique

| Route dynamique `/EBANK-SERVICE/accounts` | Route statique `/accounts` |
|:--:|:--:|
| ![Route dynamique](docs/screenshots/gateway-dynamic-route.png) | ![Route statique](docs/screenshots/gateway-static-route.png) |

Les deux URL renvoient les mêmes comptes : la route dynamique est construite par la gateway à partir des services enregistrés dans Eureka.

### Swagger UI

| `ebank-service` (port 8057) | `customer-service` (port 8056) |
|:--:|:--:|
| ![Swagger ebank-service](docs/screenshots/swagger-ebank-service.png) | ![Swagger customer-service](docs/screenshots/swagger-customer-service.png) |



## 🔁 OpenFeign et tolérance aux pannes (Resilience4J)

`ebank-service` appelle `customer-service` par son nom Eureka (`CUSTOMER-SERVICE`) grâce à OpenFeign. Le client est protégé par un **Circuit Breaker** Resilience4J avec une méthode de repli :

```java
@FeignClient(name = "CUSTOMER-SERVICE")
public interface CustomerRestClient {

    @GetMapping("/customers/{id}")
    @CircuitBreaker(name = "customerService", fallbackMethod = "getDefaultCustomer")
    Customer getCustomerById(@PathVariable("id") Long id);

    default Customer getDefaultCustomer(Long id, Exception e) {
        return new Customer(id, "Not available", "Not available");
    }
    ...
}
```

**Test du Circuit Breaker :**

1. Avec tous les services démarrés, appeler `GET http://localhost:8080/accounts/{id}` : le compte est retourné avec les informations du client.
2. Arrêter `customer-service`.
3. Appeler à nouveau la même URL : au lieu d'une erreur 500, le compte est retourné avec `"customer": { "name": "Not available", "email": "Not available" }`.

## 🔌 MCP : Model Context Protocol

`customer-service` et `ebank-service` sont des **serveurs MCP** (*streamable HTTP*, endpoint `/mcp`). Leurs méthodes de service sont annotées `@McpTool`, ce qui les expose comme outils utilisables par l'agent IA :

| Service | Endpoint MCP | Outils |
|---|---|---|
| `customer-service` | `http://localhost:8056/mcp` | `getAllCustomers`, `findCustomerById`, `saveCustomer` |
| `ebank-service` | `http://localhost:8057/mcp` | `getAllBankAccounts`, `getBankAccountById`, `save` |

**Test avec un client MCP :**

```powershell
npx @modelcontextprotocol/inspector
```

Dans la page qui s'ouvre : *Transport Type* = **Streamable HTTP**, *URL* = `http://localhost:8056/mcp` (ou `8057`), puis **Connect** → onglet **Tools** → **List Tools** → exécuter un outil.



## 🤖 Agent IA

`EbankAIAgent` (module `ebank-bot`) utilise un `ChatClient` Spring AI avec :

- un **prompt système** qui limite les réponses aux clients et aux comptes bancaires (réponse « JE NE SAIS PAS » sans contexte),
- une **mémoire de conversation** (`MessageChatMemoryAdvisor`),
- les **outils MCP** exposés par `customer-service` et `ebank-service`, que le modèle appelle lui-même pour lister, consulter et créer des clients et des comptes.

Le même agent est accessible par l'API REST (`/chat`), par l'interface Angular, par Discord et par Telegram.

**Test avec un client REST :**

```
GET http://localhost:8080/EBANK-BOT/chat?query=list all customers
GET http://localhost:8080/EBANK-BOT/chat?query=how many bank accounts exist
```



### Aperçu de l'interface Angular et de l'agent

> Captures issues du dépôt d'origine (voir [Crédits](#-crédits)), qui montrent l'interface Angular et le chat avec l'agent.

| Liste des comptes (Angular) | Réponse de l'agent IA |
|:--:|:--:|
| ![Accounts](docs/screenshots/accounts.jpg) | ![EbankBOT](docs/screenshots/ebank-bot.png) |

## 💬 Discord et Telegram

Les deux bots sont **désactivés par défaut** et s'activent avec des variables d'environnement avant de lancer `ebank-bot`.

**Discord**

1. Créer une application sur <https://discord.com/developers/applications>, puis un bot (onglet *Bot* → *Reset Token*).
2. Activer **Message Content Intent** (*Privileged Gateway Intents*).
3. *OAuth2 → URL Generator* : scope `bot`, permissions *View Channels*, *Send Messages*, *Read Message History*, puis inviter le bot sur un serveur.
4. Lancer le bot :

```powershell
$env:OPENAI_API_KEY="votre-cle-openai"
$env:DISCORD_ENABLED="true"; $env:DISCORD_TOKEN="token-discord"
cd ebank-bot; .\mvnw.cmd spring-boot:run "-Dmaven.test.skip=true"
```

**Telegram**

1. Dans Telegram, ouvrir **@BotFather**, envoyer `/newbot` et récupérer le token et le nom d'utilisateur du bot.
2. Lancer le bot :

```powershell
$env:OPENAI_API_KEY="votre-cle-openai"
$env:TELEGRAM_ENABLED="true"; $env:TELEGRAM_TOKEN="token-telegram"; $env:TELEGRAM_USERNAME="NomDuBot"
cd ebank-bot; .\mvnw.cmd spring-boot:run "-Dmaven.test.skip=true"
```

On peut activer les deux bots en même temps. Il suffit ensuite d'écrire une question au bot (par exemple « liste des clients »).


## 🗂️ Données de démonstration

Au démarrage, `customer-service` crée 3 clients (Mohamed, Imane, yassine) et `ebank-service` génère 5 comptes par client (`CURRENT-ACCOUNT` ou `SAVING-ACCOUNT`, solde aléatoire), soit 15 comptes. Les bases H2 sont **en mémoire** : les données sont réinitialisées à chaque redémarrage.

## 📁 Structure du projet

```
.
├── discovery-service/   # Eureka
├── gateway-service/     # Spring Cloud Gateway
├── customer-service/    # Clients (JPA + H2, serveur MCP)
├── ebank-service/       # Comptes (JPA + H2, OpenFeign, Resilience4J, serveur MCP)
├── ebank-bot/           # Agent IA (Spring AI, client MCP, Discord, Telegram)
├── angular-front/       # Interface Angular
├── postman/             # Collection Postman
├── docs/                # Captures d'écran
├── start-all.ps1        # Lancement de tous les services (Windows)
└── README.md
```

## 🩺 Dépannage

| Problème | Cause probable et solution |
|---|---|
| `404` sur `/EBANK-BOT/chat` via la gateway | `ebank-bot` n'est pas enregistré dans Eureka (non démarré ou en erreur). Vérifier <http://localhost:8761>, attendre ~30 s ou redémarrer la gateway |
| `429 : You have no credits remaining` | Le compte API OpenAI n'a pas de crédit : en ajouter sur la page de facturation OpenAI |
| `Error removing old webhook ... 404` | Token Telegram invalide : le vérifier avec BotFather |
| `Token may not be empty` (Discord) | Définir `DISCORD_TOKEN` (la bibliothèque Discord exige un token au démarrage) |
| `No servers available for service: CUSTOMER-SERVICE` | `customer-service` doit être démarré avant `ebank-service` |
| `Non-parseable POM` | Le fichier `pom.xml` ne doit pas commencer par une ligne vide |

## 👤 Auteur

**Oumnia El-assal** — [@asalomni](https://github.com/asalomni)

## 🙏 Crédits

Le module `ebank-bot`, le front `angular-front` et les captures de l'interface Angular et du chat proviennent du dépôt d'origine. Ils ont été adaptés à ce projet : packages `com.example`, ports 8056 / 8057 / 8080, Spring Boot 4.2 / Spring Cloud 2026.0, activation optionnelle de Discord et Telegram, Swagger sur chaque service et Circuit Breaker sur le client Feign.
