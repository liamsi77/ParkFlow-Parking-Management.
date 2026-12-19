# 🅿️ ParkFlow — Système Intelligent de Gestion de Parking

Projet académique **Java EE (Jakarta EE 10)** — plateforme complète de gestion de parkings :
réservations avec QR code, entrée/sortie automatique avec **calcul de durée et de tarif**,
paiements, abonnements et **tableau de bord statistique temps réel**, reliés à la base MySQL
existante `parking_db`.

---

## 🧰 Stack technique

| Couche | Technologie |
|---|---|
| Langage | Java 17 (compilé via `<release>17</release>`) |
| Serveur | Apache Tomcat 10.1.48 (Servlet 6 / Jakarta EE 10) |
| Web | JSP 3.1, JSTL (`jakarta.tags.*`), Taglib maison (`/tags/app`) |
| ORM | JPA 3.1 / Hibernate 6.6 (transactions `RESOURCE_LOCAL`) |
| Base | MySQL 8.0 — base existante `parking_db` (8 tables, jamais recréée) |
| QR Code | ZXing 3.5.3 (génération PNG côté serveur) |
| Graphiques | Chart.js 4.4.7 (servi localement, pas de CDN à l'exécution) |
| JSON | Gson 2.11.0 (API `/api/stats`) |
| Build | Maven (`finalName` → `parking.war`) |

---

## ✨ Fonctionnalités

### Authentification & rôles
- Connexion par email + mot de passe **PBKDF2-HMAC-SHA256** (120 000 itérations, sel aléatoire)
- Protection **session fixation** (nouvelle session à chaque connexion), expiration 30 min
- **3 rôles** appliqués côté serveur par `SecurityFilter` :
  - **ADMIN** — accès complet (y compris `/utilisateurs`)
  - **EMPLOYE** — tout sauf la gestion des comptes
  - **CLIENT** — ses réservations, ses véhicules, ses paiements/abonnements (données cloisonnées)

### Modules CRUD (≥ 4 entités exigées, 6 livrées)
`Utilisateurs` · `Parkings` · `Places` · `Véhicules` · `Tarifs` · `Abonnements`
(+ `Réservations` et `Paiements` gérés par services métier)

### Règles métier non triviales
1. **Tarification automatique** (`PricingService`) : durée arrondie à l'heure supérieure,
   minimum 1 h, **plafond journalier** (le prix du jour n'est jamais dépassé).
2. **Abonnement actif → sortie gratuite** : si un abonnement `ACTIF` couvre le parking ce jour-là,
   le montant est forcé à `0` et la réservation passe en `PAYE`.
3. **Détection de chevauchement** : deux réservations actives sur la même place aux mêmes créneaux
   sont refusées (`ReservationService`).
4. **Cohérence des capacités** : `capacité parking ≥ places existantes`, et toute nouvelle place
   ne doit pas faire dépasser la capacité.
5. **Cohérence tarifaire** : le tarif appartient au même parking que la place réservée,
   `prix_jour ≥ 24 × prix_heure`, période de validité valide.
6. **Encaissement contrôlé** : impossible d'encaisser plus que le solde restant ;
   remboursement/recalcul automatique du statut `PAYE / PARTIEL / NON_PAYE / REMBOURSE`.

### Entrée / Sortie (guichet)
- Recherche par **QR code, immatriculation ou n° de réservation**
- Entrée : horodatage réel → `EN_COURS`, place → `OCCUPEE` (transaction atomique)
- Sortie : durée réelle → calcul du montant → `TERMINEE`, place → `LIBRE`
- Contrôles : place hors service, place déjà occupée, réservation expirée

### QR Code
- Généré automatiquement à la création de chaque réservation (`code_qr` unique)
- Image PNG servie par `/qr?code=…` (affichée, téléchargeable, encodage UTF-8)

### Statistiques
- **Tableau de bord** : revenus jour/mois/total, entrées/sorties, taux d'occupation,
  réservations actives, abonnements expirant sous 7 jours, agrégats parkings/clients/véhicules
- **Graphiques** : revenus 7 jours, revenus 12 mois, occupation par parking (empilé),
  réservations par statut, modes de paiement, top 5 des parkings
- **API JSON** : `GET /api/stats` (sérialisation Gson)
- Variante **CLIENT** : ses réservations, ses dépenses, son abonnement

---

## 🚀 Démarrage

### Prérequis
- JDK **17 à 21** pour Tomcat (Hibernate/Byte Buddy) — le build accepte tout JDK ≥ 17
- MySQL 8.0 sur `127.0.0.1:3306` avec la base **`parking_db`** (root / 123456)
- Maven (le script le détecte automatiquement, y compris via le wrapper `~/.m2/wrapper`)

### Installation (une fois)

```powershell
.\scripts\setup.ps1
```

Télécharge et installe **Tomcat 10.1.48** dans `tools/tomcat`, détecte un JDK 17-21,
vérifie MySQL et `parking_db`.

### Build + lancement

```powershell
.\scripts\run.ps1            # mvn package → déploiement → démarrage
.\scripts\run.ps1 -NoBuild   # redémarrage sans rebuild
.\scripts\run.ps1 -Stop      # arrêt
```

➡️ **http://localhost:8080/parking/**

### Comptes de démonstration

| Rôle | Email | Mot de passe |
|---|---|---|
| Administrateur | `anas@gmail.com` | `Admin@123` |
| Employé | `ismail@gmail.com` | `Employe@123` |
| Client | `imad@gmail.com` | `Client@123` |
| Client | `youssef@gmail.com` | `Client@123` |

> Les mots de passe sont des hachages **PBKDF2** générés par
> `ma.parking.util.PasswordUtil` (jamais stockés en clair).

---

## 🏗 Architecture

```
Requête HTTP
   │
   ▼
EncodingFilter ──► ExceptionFilter ──► SecurityFilter   (web.xml, ordre imposé)
   │                    │                    │  session + rôles
   ▼                    ▼                    ▼
Servlet (@WebServlet)  ──  validation (Form/Parse)  ──►  Service (règles métier)
   │                                                          │
   │                                                          ▼
   │                                                   Repository (JPA/Hibernate)
   │                                                          │
   ▼                                                          ▼
JSP (/views/*.jsp + /fragments/*.jspf + TLD /tags/app) ◄── MySQL parking_db
```

- **Config** : `JpaUtil` (EntityManager par transaction, traduction des exceptions SQL),
  `AppContextListener` (test de connexion au démarrage)
- **DTO** : `UserSession`, `Form` + 9 formulaires typés avec erreurs par champ
- **Exception** : `AppException` → `BusinessException` / `ValidationException` / `NotFoundException`,
  interceptées par `ExceptionFilter` → page `error.jsp` stylée (404/400/403/500), **jamais**
  de détail technique exposé
- **Présentation** : fragments réutilisables (`head/sidebar/topbar/footer`), fonctions JSP
  (`app:money`, `app:dt`, `app:dur`, `app:badge`, `app:pct`, `app:initials`)

### Arborescence

```
parking intelligent/
├── pom.xml
├── scripts/
│   ├── setup.ps1                 # 1re installation (Tomcat + JDK + MySQL)
│   └── run.ps1                   # build + déploiement + démarrage
├── src/main/java/ma/parking/
│   ├── config/                   # JpaUtil, AppContextListener
│   ├── controller/               # 12 servlets (Auth, Dashboard, CRUD, QR, Stats…)
│   ├── service/                  # règles métier (Pricing, Reservation, EntreeSortie…)
│   ├── repository/               # requêtes JPA (dont StatsRepository : agrégats SQL)
│   ├── model/                    # 8 entités JPA mappées sur parking_db
│   ├── dto/                      # UserSession + Formulaires validés
│   ├── exception/                # hiérarchie d'exceptions
│   ├── filter/                   # encoding, exceptions, sécurité
│   └── util/                     # PasswordUtil, Fmt, WebUtil, Parse, QrCodeService
└── src/main/webapp/
    ├── WEB-INF/                  # web.xml + TLD app.tld
    ├── fragments/                # head, sidebar, topbar, footer (.jspf)
    ├── views/                    # 13 pages JSP (login → dashboard → CRUD → stats)
    └── assets/                   # css/style.css, js/app.js, js/charts.js, img/, vendor/
```

---

## 🗄 Base de données

Aucune modification structurelle : le projet s'adapte au schéma existant
(noms de colonnes `id_*`, contraintes CHECK, ENUM MySQL).

| Table | Rôle |
|---|---|
| `utilisateur` | comptes (ADMIN / EMPLOYE / CLIENT) |
| `parking` | sites, capacité, horaires |
| `place` | places (type, statut) |
| `vehicule` | véhicules par client |
| `tarif` | prix heure/jour par parking et période |
| `reservation` | créneaux, QR, entrée/sortie réelles, montant |
| `paiement` | encaissements / remboursements |
| `abonnement` | formules hebdo / mensuel / annuel |

---

## ✅ Points forts

- **Transactions atomiques** : chaque opération métier multi-écritures (entrée/sortie,
  création de réservation, encaissement) tient dans **une seule transaction**.
- **Aucune fausse donnée** : chaque chiffre du tableau de bord provient d'une agrégation SQL
  réelle (`StatsRepository`) ; les graphiques sont remplis depuis le serveur (Gson → Chart.js).
- **Sécurité** : hachage PBKDF2, filtre de rôles serveur, échappement systématique (`c:out`),
  anti open-redirect sur `next`, pas de détail technique en réponse d'erreur.
- **UI premium responsive** : sidebar dégradée sombre, cartes KPI, tables triables,
  modales, toasts, off-canvas mobile — 100 % câblé au backend.
