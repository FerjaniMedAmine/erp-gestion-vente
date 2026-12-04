# Gestion de vente · Démo locale

Cette première version permet de consulter et de créer des clients, des produits et des services. React affiche les deux listes et leurs formulaires. Spring Boot contrôle les droits et enregistre les fiches dans PostgreSQL.

## Démarrer

Depuis le dossier `sales-demo`, lancer `./start.sh`, puis ouvrir **http://127.0.0.1:8086**. La première exécution télécharge les dépendances. Le script utilise Java 21, Maven, Node.js, npm, OpenSSL et les outils serveur de PostgreSQL. React et l’API sont servis à la même adresse.

Se connecter avec un des comptes suivants. Leur mot de passe commun pour cette démo est **VenteDemo123!**.

| Compte | Consulter clients et produits | Créer un client | Créer un produit |
|---|---|---|---|
| lecteur | Oui | Non | Non |
| commercial | Oui | Oui | Non |
| responsable | Oui | Oui | Oui |

Ces droits sont une proposition pour le prototype. Pour essayer le parcours complet, choisir **Responsable commercial**, créer un client, puis ouvrir **Produits** et saisir une référence, une désignation, un type, un prix HT et une devise. Se reconnecter en **Lecteur** pour consulter les fiches créées. Chaque compte a un seul rôle, qui accorde plusieurs permissions.

## Modèle de données

Les définitions SQL sont dans `src/main/resources/schema.sql`. Les rôles, les permissions et les trois utilisateurs de démonstration sont initialisés par `data.sql`.

| Table | Contenu |
|---|---|
| customers | Identifiant, nom ou raison sociale, e-mail unique sans distinction de casse, téléphone et adresse de facturation facultatifs |
| products | Identifiant, référence unique mise en majuscules, désignation, bien ou service, prix unitaire HT et devise (CDF, EUR ou USD) |
| app_users | Identifiant de connexion, empreinte du mot de passe et rôle |
| roles | Codes des rôles |
| permissions | Droits de consultation et de création par type de fiche |
| role_permissions | Association entre les rôles et leurs permissions |

La base `erp_vente` utilise une instance PostgreSQL locale au projet sur le port **55438**. Son répertoire de données et son mot de passe généré se trouvent dans `.local/`, exclu du suivi de versions. Les données restent disponibles après redémarrage. Pour examiner les tables avec psql depuis ce dossier :

```sh
PGPASSWORD="$(cat .local/db-password)" psql -h 127.0.0.1 -p 55438 -U vente_demo -d erp_vente
```

Dans psql, utiliser `\dt` pour afficher les tables et `TABLE customers;` ou `TABLE products;` pour lire les fiches. Les comptes de démonstration servent à se connecter à l’application. Le compte PostgreSQL sert à la connexion de Spring.

Pour arrêter l’application lancée par `./start.sh`, utiliser Ctrl+C. Pour arrêter aussi sa base locale :

```sh
"$(pg_config --bindir)/pg_ctl" -D "$PWD/.local/postgres" stop
```
