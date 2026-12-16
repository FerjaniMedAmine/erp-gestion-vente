# Gestion de vente · Démo locale

Le catalogue de produits et services est public. Un compte client permet de passer une commande et de suivre sa confirmation. L’administration gère les produits, les prix, les clients, les commandes et les paramètres de vente.

## Démarrer

Prérequis : Java 21, IntelliJ IDEA avec le projet Maven importé, Node.js avec npm et un serveur PostgreSQL en cours d’exécution.

1. Dans pgAdmin, faire un clic droit sur **Databases**, puis choisir **Create → Database**. Créer la base `erp_vente` avec le compte PostgreSQL utilisé par l’application comme propriétaire. Si la base existe déjà, utiliser ses paramètres de connexion.
2. Ouvrir `.env` à la racine du projet ou le créer à partir de `.env.example`. Renseigner `SALES_DB_PASSWORD` et adapter `SALES_DB_USER` et `SALES_DB_URL` aux paramètres du serveur pgAdmin. Configurer `SALES_ADMIN_EMAIL` et `SALES_ADMIN_PASSWORD` pour activer la connexion administrateur. Le mot de passe administrateur doit contenir au moins 12 caractères et au plus 72 octets.
3. Dans IntelliJ, ouvrir `frontend/package.json`. Au premier lancement, choisir **Run 'npm install'** dans le menu contextuel. Cliquer ensuite sur l’icône d’exécution à côté du script `build`. Relancer ce script après une modification de React.
4. Recharger le projet depuis la fenêtre **Maven** d’IntelliJ après une modification de `pom.xml`. Ouvrir `SalesApplication.java` et cliquer sur l’icône verte à côté de `main`. Spring Boot lit `.env` depuis la racine du projet. Dans le navigateur, ouvrir **http://127.0.0.1:8086**.

Git ignore le fichier `.env`. Spring le lit comme un fichier Java Properties. Saisir les valeurs sans guillemets et doubler les barres obliques inverses (`\`) qui font partie du mot de passe. Les variables d’environnement déjà définies restent prioritaires.

Pour ouvrir l’administration, aller directement à **http://localhost:8086/#administration**. Le compte administrateur unique est configuré dans `.env`. Après une modification de ses identifiants, relancer Spring Boot. Le formulaire d’inscription du catalogue crée des comptes clients.

## Parcours de vente

1. Dans **Administration → Produits et prix**, ajouter un produit ou un service avec un prix HT et une devise.
2. Dans **Catalogue**, ajouter des articles de même devise au panier. Au moment de commander, créer un compte client avec une adresse e-mail inédite ou se connecter. Dans **Mes commandes**, la commande apparaît en attente de confirmation.
3. Dans **Administration → Commandes**, vérifier et confirmer la commande. Le serveur conserve le prix HT de chaque article au moment de la commande. Les modifications du catalogue s’appliquent aux nouvelles commandes.

Dans **Administration → Paramètres**, modifier le nom de la boutique, ouvrir ou fermer les commandes en ligne, ou exiger un devis. La fermeture empêche les nouvelles demandes et les acceptations. Le refus et la consultation restent disponibles.

## Gestion des stocks

Dans **Administration → Produits et prix**, saisir le stock initial de chaque bien. Les services n’ont pas de limite de stock. À la première mise à jour, les biens existants démarrent à zéro. Dans **Administration → Stocks**, saisir le nombre d’unités disponibles après déduction des commandes déjà prises. Les anciennes commandes ne sont pas déduites rétroactivement.

Pour une réception ou une correction, sélectionner **Gérer le stock**, saisir le nouveau total disponible et indiquer le motif. La fiche affiche les 100 derniers mouvements. Le filtre **Ruptures uniquement** permet de repérer les produits à réapprovisionner.

Une demande de devis reste possible en cas de rupture et ne réserve rien. La création d’une commande, directe ou issue d’un devis, déduit les quantités immédiatement. Si un article manque, toute la commande est refusée. Le client peut actualiser les stocks et réessayer après réapprovisionnement. La confirmation ne déduit rien de plus.

## Gestion des devis

1. Dans **Panier**, sélectionner **Demander un devis** avec un compte client. Si le devis est obligatoire, cette option remplace la commande directe.
2. Dans **Administration → Devis**, vérifier les quantités, ajuster les prix unitaires HT, appliquer une remise globale en pourcentage et choisir la date de validité. **Envoyer le devis** publie une offre définitive dans l’espace client. Aucun e-mail n’est envoyé.
3. Dans **Mes devis**, actualiser la liste, consulter la demande initiale et télécharger le PDF. Le client peut accepter ou refuser jusqu’à la fin de la date indiquée, selon le calendrier du serveur.
4. L’acceptation crée une seule commande en attente de confirmation. La remise est appliquée au prix unitaire HT, arrondi au centime le plus proche (demi-centime vers le haut) avant multiplication par la quantité. Les changements du catalogue ne modifient pas l’offre.

Pour tester l’API, lancer l’application avec une base locale jetable et exécuter `node src/test/quotes.mjs` avec les mêmes variables d’environnement `SALES_PORT`, `SALES_ADMIN_EMAIL` et `SALES_ADMIN_PASSWORD`. Le test modifie les paramètres temporairement et conserve les fiches et transactions créées.

Après connexion, React envoie un JWT dans l’en-tête `Authorization` des requêtes protégées. Spring Security vérifie la signature RSA, l’expiration et l’autorisation client ou administrateur. Le jeton dure 30 minutes. React le conserve en mémoire et un redémarrage de Spring génère une nouvelle clé de signature pour cette démo locale.

## Modèle de données

Les entités JPA dans `src/main/java/erp/sales/model` définissent les tables. Au démarrage, Hibernate crée les tables manquantes ou met à jour leur structure avec `spring.jpa.hibernate.ddl-auto=update`. Les requêtes Hibernate sont affichées avec `spring.jpa.show-sql=true`.

React envoie les requêtes HTTP au contrôleur Spring MVC et affiche les résultats. Le contrôleur valide les formulaires, le service applique les règles du catalogue et les repositories Spring Data JPA lisent et enregistrent les entités dans PostgreSQL.

| Table | Contenu |
|---|---|
| customers | Identifiant, nom ou raison sociale, e-mail unique sans distinction de casse, téléphone et adresse de facturation facultatifs |
| products | Identifiant, référence unique mise en majuscules, désignation, bien ou service, prix unitaire HT et devise (CDF, EUR ou USD) |
| customer_accounts | Fiche client et empreinte BCrypt du mot de passe |
| stock_movements | Produit, date, variation, solde, motif et commande éventuelle |
| sales_orders | Client, statut, date, total HT et devise d’une commande |
| sales_order_lines | Articles, quantités et prix HT conservés pour chaque commande |
| quotations | Client, devise, dates, remise et lien vers la commande créée |
| quotation_requests | Articles, quantités et prix HT demandés |
| quotation_offers | Quantités et prix unitaires HT proposés avant remise |
| shop_settings | Nom de la boutique, ouverture des commandes et exigence de devis |

Dans `psql`, utiliser `\dt` pour afficher les tables et `TABLE customers;` ou `TABLE products;` pour lire les fiches.
