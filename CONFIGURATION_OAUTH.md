# Configuration Google et Facebook – Connexion / Inscription

Suis ces étapes pour que les boutons « Se connecter avec Google » et « Se connecter avec Facebook » fonctionnent.

---

## Partie 1 : Google

### 1. Créer un projet Google Cloud

1. Va sur : **https://console.cloud.google.com/**
2. Connecte-toi avec ton compte Google.
3. En haut à gauche, clique sur le menu **Projet** → **Nouveau projet**.
4. Donne un nom (ex. : « Mon site voyage ») → **Créer**.

### 2. Activer l’API « Connexion Google »

1. Dans le menu de gauche : **APIs et services** → **Bibliothèque**.
2. Cherche **« Connexion Google »** ou **« Google+ API »** (ou **« Google Identity »**).
3. Ouvre **« Connexion Google »** (ou l’équivalent pour l’authentification) → **Activer**.

### 3. Créer les identifiants OAuth

1. Menu de gauche : **APIs et services** → **Identifiants**.
2. Clique sur **+ Créer des identifiants** → **ID client OAuth**.
3. Si on te demande de configurer l’écran de consentement :
   - Choisis **Externe** (ou **Interne** si c’est un compte Google Workspace).
   - Remplis **Nom de l’application** et **E-mail d’assistance**.
   - Enregistre et reviens aux **Identifiants**.
4. À nouveau : **+ Créer des identifiants** → **ID client OAuth**.
5. **Type d’application** : **Application Web**.
6. **Nom** : par ex. « Mon site – Web ».
7. **URI de redirection autorisés** : clique **+ Ajouter un URI** et mets **exactement** :
   ```
   http://localhost:8000/connect/google/check
   ```
   (Si tu utilises un autre domaine plus tard, ajoute aussi son URI, ex. : `https://mondomaine.com/connect/google/check`.)
8. Clique **Créer**.
9. Une fenêtre s’ouvre avec :
   - **ID client** (longue chaîne se terminant par `.apps.googleusercontent.com`)
   - **Secret client**
10. **Copie ces deux valeurs** : tu les colleras dans le fichier `.env` à l’étape 3.

---

## Partie 2 : Facebook

### 1. Créer une application Facebook

1. Va sur : **https://developers.facebook.com/**
2. Connecte-toi avec ton compte Facebook.
3. Clique sur **Mes applications** → **Créer une application**.
4. Choisis le type **Consommateur** (ou **Connexion avec Facebook** si tu ne vois que ça) → **Suivant**.
5. Donne un **nom d’application** (ex. : « Mon site voyage ») et ton **E-mail de contact** → **Créer une application**.

### 2. Configurer « Connexion avec Facebook » (Facebook Login)

1. Dans le tableau de bord de l’application, cherche **Connexion avec Facebook** (ou **Facebook Login**) → **Paramètres**.
2. Dans **URI de redirection OAuth valides**, clique **+ Ajouter un URI** et mets **exactement** :
   ```
   http://localhost:8000/connect/facebook/check
   ```
3. Clique **Enregistrer les modifications**.

### 3. Récupérer l’ID et le secret

1. Dans le menu de gauche : **Paramètres** → **Paramètres de base**.
2. Tu vois :
   - **ID d’application**
   - **Clé secrète de l’application** (clique sur **Afficher** pour la voir).
3. **Copie ces deux valeurs** : tu les colleras dans le fichier `.env` à l’étape 3.

### 4. (Optionnel) Mode développement

- En **mode développement**, seuls les comptes des testeurs ajoutés dans l’app peuvent se connecter.
- Pour que tout le monde puisse se connecter, il faudra plus tard passer l’application en **Mode Live** dans Paramètres de base.

---

## Partie 3 : Mettre les identifiants dans ton projet

1. Ouvre le fichier **`.env`** à la racine du projet (dans `trava_projet`).
2. Trouve le bloc :
   ```env
   ###> OAuth Google & Facebook ###
   OAUTH_GOOGLE_CLIENT_ID=
   OAUTH_GOOGLE_CLIENT_SECRET=
   OAUTH_FACEBOOK_CLIENT_ID=
   OAUTH_FACEBOOK_CLIENT_SECRET=
   ###< OAuth Google & Facebook ###
   ```
3. Remplace par tes vraies valeurs (sans espaces autour du `=`) :
   ```env
   ###> OAuth Google & Facebook ###
   OAUTH_GOOGLE_CLIENT_ID=ton_id_client_google.apps.googleusercontent.com
   OAUTH_GOOGLE_CLIENT_SECRET=ton_secret_client_google
   OAUTH_FACEBOOK_CLIENT_ID=ton_id_application_facebook
   OAUTH_FACEBOOK_CLIENT_SECRET=ta_cle_secrete_facebook
   ###< OAuth Google & Facebook ###
   ```
4. Enregistre le fichier `.env`.

---

## Partie 4 : Tester

1. Démarre le serveur (si ce n’est pas déjà fait) :
   ```bash
   cd c:\Users\Jemaa\trava_projet
   php -S localhost:8000 -t public
   ```
2. Ouvre ton navigateur et va sur : **http://localhost:8000/login** ou **http://localhost:8000/register**.
3. Clique sur **Google** ou **Facebook**.
4. Tu es redirigé vers Google ou Facebook → connecte-toi (ou choisis un compte).
5. Après autorisation, tu reviens sur ton site et tu dois être connecté.

---

## En cas de problème

| Problème | À vérifier |
|----------|------------|
| « redirect_uri mismatch » (Google) | L’URI dans Google doit être **exactement** : `http://localhost:8000/connect/google/check` |
| « URL non autorisée » (Facebook) | L’URI dans Facebook doit être **exactement** : `http://localhost:8000/connect/facebook/check` |
| Erreur 500 ou page blanche | Vérifie que les 4 variables sont bien remplies dans `.env` (sans guillemets) |
| Facebook : « L’application est en mode développement » | Seuls les comptes testeurs peuvent se connecter ; ou passe l’app en « Mode Live » |

---

## Résumé des URLs à utiliser

- **En local (ton PC)** :
  - Google : `http://localhost:8000/connect/google/check`
  - Facebook : `http://localhost:8000/connect/facebook/check`
- **En production** (plus tard) : remplace `localhost:8000` par ton vrai domaine (ex. `https://mondomaine.com`).

Une fois ces étapes faites, Google et Facebook seront en marche sur ton site.
