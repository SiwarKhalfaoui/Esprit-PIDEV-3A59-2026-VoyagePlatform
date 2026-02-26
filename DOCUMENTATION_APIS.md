# Documentation des APIs du projet piReadySymfony

Ce document décrit **chaque API** utilisée dans le projet : où elle est utilisée, comment elle est configurée et le flux du code. **Aucun code n’est modifié** — c’est une documentation pour comprendre le projet.

---

## 1. API OpenAI (résumé IA utilisateur)

### Rôle
Génère une **phrase courte** qui résume un profil utilisateur (nom, prénom, email, rôles) pour la page « Voir » d’un utilisateur dans l’administration.

### Où c’est dans le code
- **Service** : `src/Service/UserSummaryAiService.php`
- **Utilisation** : `src/Controller/UserController.php` → méthode `show()` (fiche utilisateur)
- **Template** : `templates/user/show.html.twig` (bloc « Résumé IA »)
- **Config** : `config/services.yaml` (injection de `OPENAI_API_KEY`)

### Variables d’environnement
- **`.env` / `.env.local`** : `OPENAI_API_KEY=sk-...`  
  Clé créée sur : https://platform.openai.com/api-keys

### Flux du code

1. **UserController::show()**  
   Reçoit l’utilisateur à afficher et le `UserSummaryAiService`.  
   Appelle `$userSummaryAi->getSummary($user)` et passe le résultat au template (`ai_summary`, `ai_error`).

2. **UserSummaryAiService::getSummary()**  
   - Vérifie que la clé API est présente et commence par `sk-`.  
   - **Cache** : clé `user_ai_summary_{id}`, TTL 1 h. Si une valeur est en cache, elle est renvoyée sans appeler l’API.  
   - Sinon, appelle `callOpenAi()` et met le résultat en cache en cas de succès.  
   - En cas d’erreur (ex. 429), rien n’est mis en cache et le message d’erreur est renvoyé.

3. **UserSummaryAiService::callOpenAi()** (privé)  
   - Construit un **prompt** : une phrase demandant un résumé (prénom, nom, email, rôles), max 15 mots.  
   - **Requête HTTP** : `POST https://api.openai.com/v1/chat/completions`  
     - Headers : `Authorization: Bearer {OPENAI_API_KEY}`, `Content-Type: application/json`  
     - Body JSON : modèle `gpt-3.5-turbo`, un message `user` avec le prompt, `max_tokens: 80`, timeout 15 s.  
   - Lit la réponse : `choices[0].message.content` = texte du résumé.  
   - Retourne `['summary' => ...]` ou `['error' => message]` (ex. quota dépassé = HTTP 429).

### Résumé
- **Une seule API** : Chat Completions OpenAI.  
- **Cache 1 h** par utilisateur pour limiter les appels et éviter les 429.  
- **Erreurs** : affichées dans le template (clé manquante, 429, etc.) sans casser la page.

---

## 2. Envoi d’emails (Symfony Mailer + SMTP / Mailtrap)

### Rôle
Envoi des **emails applicatifs** : réinitialisation de mot de passe, etc. Le transport est configurable (Mailtrap en dev, SMTP réel en prod).

### Où c’est dans le code
- **Contrôleur** : `src/Controller/ForgotPasswordController.php` (lien « Mot de passe oublié »)
- **Config** : `config/packages/mailer.yaml`  
- **Variables** : `MAILER_DSN`, `MAILER_FROM` dans `.env` / `.env.local`

### Variables d’environnement
- **MAILER_DSN** : DSN du transport (ex. Mailtrap sandbox)  
  Exemple : `smtp://USER:PASSWORD@sandbox.smtp.mailtrap.io:2525`  
  Les identifiants viennent de Mailtrap → Inbox → SMTP Settings.
- **MAILER_FROM** : Adresse expéditrice (ex. `jemaa.essia@esprit.tn`).

### Flux du code (Mot de passe oublié)

1. **ForgotPasswordController::request()**  
   - Affiche le formulaire « Mot de passe oublié » (email).
2. À la soumission valide :  
   - Récupère l’email, cherche un `User` avec cet email.  
   - Message flash : « Si un compte existe… vous recevrez un email ».  
   - Si un utilisateur existe :  
     - Génère un token (32 bytes en hex), enregistre le token et sa date d’expiration (+1 h) en base.  
     - Génère l’URL absolue de réinitialisation : `app_reset_password` avec `token`.  
     - Construit un **Email** (Symfony `Email`) :  
       - De : `mailer_from`  
       - À : email de l’utilisateur  
       - Sujet : « Réinitialisation de votre mot de passe »  
       - Corps HTML : template `security/reset_password_email.html.twig` avec `resetUrl` et `expiresAt`.  
     - `$mailer->send($emailMessage)` envoie l’email via le **transport défini par MAILER_DSN**.  
     - En cas d’exception : message flash d’erreur (et en dev, le détail de l’erreur).  
   - Redirection vers la même page (formulaire).

### Résumé
- **Pas d’API REST** : utilisation du **Symfony Mailer** avec un DSN SMTP.  
- En dev avec **Mailtrap** : les emails n’arrivent pas dans une vraie boîte, ils sont dans l’inbox Mailtrap.  
- **MAILER_DSN** et **MAILER_FROM** suffisent pour ce flux ; aucun autre endpoint externe n’est appelé ici.

---

## 3. API Mailtrap (commande `app:send-mail`)

### Rôle
Envoi d’un **email de test** via l’**API HTTP Mailtrap** (pas le SMTP), pour tester la configuration Mailtrap (token, inbox).

### Où c’est dans le code
- **Commande** : `src/Command/SendMailCommand.php` (nom : `app:send-mail`)
- **Config** : `config/services.yaml` (bind `MAILTRAP_API_TOKEN`, `MAILTRAP_INBOX_ID`)

### Variables d’environnement
- **MAILTRAP_API_TOKEN** : token API Mailtrap (https://mailtrap.io/api-tokens).  
- **MAILTRAP_INBOX_ID** : (optionnel) ID de l’inbox cible. Si vide ou non numérique, la commande utilise le mode « non sandbox » selon la doc du client.

### Flux du code

1. **SendMailCommand::execute()**  
   - Vérifie que `MAILTRAP_API_TOKEN` est défini et différent de `<YOUR_API_TOKEN>`.  
   - Détermine si on utilise un inbox (sandbox) : `MAILTRAP_INBOX_ID` numérique → `inboxId` renseigné, `isSandbox: true`.  
   - **MailtrapClient::initSendingEmails()** : initialise le client avec la clé API, `isSandbox` et éventuellement `inboxId`.  
   - Construit un **MailtrapEmail** :  
     - De : `hello@demomailtrap.co`  
     - À : `jemaaessia49@gmail.com` (en dur dans la commande)  
     - Sujet / catégorie / corps texte fixe.  
   - `$mailtrap->send($email)` envoie l’email via l’**API Mailtrap**.  
   - Affiche le succès et la réponse JSON (via `ResponseHelper::toArray()`).  
   - En cas d’exception : affiche l’erreur et retourne `Command::FAILURE`.

### Résumé
- **API utilisée** : API Mailtrap (envoi d’emails via HTTP), via le bundle/client PHP Mailtrap.  
- **Indépendant du Mailer Symfony** : cette commande ne touche pas à `MAILER_DSN` ; c’est un test direct Mailtrap.  
- Les emails envoyés par cette commande apparaissent dans l’inbox Mailtrap (ou selon la config du compte).

---

## 4. reCAPTCHA v3 (Google)

### Rôle
Protection **anti-bot** sur certains formulaires (ex. mot de passe oublié). En **prod** uniquement dans le code actuel (désactivé en dev pour éviter le message « automate queries »).

### Où c’est dans le code
- **Formulaire** : `src/Form/ForgotPasswordFormType.php` (champ `captcha` de type `Recaptcha3Type`, ajouté seulement si `kernel.environment === 'prod'`)
- **Contrainte** : `Recaptcha3` sur ce champ (validation côté serveur)
- **Config** : `config/packages/karser_recaptcha3.yaml`  
- **Template** : `templates/security/forgot_password.html.twig` (affichage du champ seulement si `form.captcha` est défini)
- **Services** : `config/services.yaml` (injection de `kernel.environment` dans `ForgotPasswordFormType`)

### Variables d’environnement
- **RECAPTCHA3_KEY** : clé « site » (côté navigateur).  
- **RECAPTCHA3_SECRET** : clé « secrète » (côté serveur).  
  Création : https://www.google.com/recaptcha/admin/create (reCAPTCHA v3).

### Flux du code

1. **Affichage du formulaire (prod)**  
   - `ForgotPasswordFormType` ajoute le champ `captcha` (Recaptcha3Type) avec l’action `forgot_password` et la locale `fr`.  
   - Le template inclut un script reCAPTCHA et affiche le champ si `form.captcha` est défini.

2. **Soumission**  
   - Le navigateur envoie un **token reCAPTCHA** (obtenu via l’API reCAPTCHA côté client).  
   - Le bundle **Karser** envoie ce token à l’API Google pour vérification (score, etc.).  
   - **Contrainte Recaptcha3** : si la vérification échoue ou que le score est sous le seuil (`score_threshold: 0.5` dans la config), le formulaire est invalide.  
   - Si valide, le contrôleur traite le formulaire (envoi email mot de passe oublié, etc.).

### Résumé
- **API Google** : reCAPTCHA v3 (vérification du token côté serveur).  
- **Config** : `karser_recaptcha3.yaml` (site_key, secret_key, score_threshold).  
- En **dev** : le champ reCAPTCHA n’est pas ajouté au formulaire, donc pas d’appel à Google et pas de message « automate queries » sur cette page.

---

## 5. OAuth 2 Google (connexion avec Google)

### Rôle
Permet de **se connecter avec un compte Google** (création ou liaison d’un utilisateur à partir des infos Google).

### Où c’est dans le code
- **Contrôleur** : `src/Controller/OAuthController.php`  
  - `connect_google_start` : redirection vers Google  
  - `connect_google_check` : URL de retour après autorisation (gérée par l’authenticator)
- **Authenticator** : `src/Security/GoogleFacebookAuthenticator.php`  
  - Supporte la route `connect_google_check`, récupère le token, récupère l’utilisateur Google, crée ou lie l’utilisateur en base
- **Config** : `config/packages/knpu_oauth2_client.yaml` (client `google` avec `client_id`, `client_secret`, `redirect_route`)

### Variables d’environnement
- **OAUTH_GOOGLE_CLIENT_ID**  
- **OAUTH_GOOGLE_CLIENT_SECRET**  
  Création : https://console.cloud.google.com/apis/credentials  
  URI de redirection autorisée : par ex. `http://localhost:8000/connect/google/check` (ou le domaine de prod).

### Flux du code

1. **Clic « Se connecter avec Google »**  
   - Lien vers `connect_google_start`.  
   - **OAuthController::connectGoogle()** : utilise `ClientRegistry` pour obtenir le client `google` et fait une **redirection** vers la page d’autorisation Google (scopes `email`, `profile`).

2. **Après autorisation sur Google**  
   - Google redirige vers l’URL configurée (ex. `/connect/google/check`).  
   - **GoogleFacebookAuthenticator** :  
     - `supports()` : vrai pour la route `connect_google_check`.  
     - `authenticate()` :  
       - Récupère le **access token** via le client OAuth2.  
       - Appel à **Google** pour récupérer l’utilisateur (email, id, nom, prénom).  
       - Cherche un utilisateur avec `googleId` = id Google → le retourne.  
       - Sinon, cherche par **email** → si trouvé, met à jour `googleId` et le retourne.  
       - Sinon, **crée** un nouvel `User` (email, nom, prénom, googleId, mot de passe aléatoire hashé, `isVerified = true`).  
     - `onAuthenticationSuccess()` : redirection vers le dashboard admin ou la home selon le rôle.  
     - `onAuthenticationFailure()` : message flash et redirection vers la page de connexion.

### Résumé
- **API utilisée** : OAuth 2 Google (autorisation + endpoint utilisateur Google pour email/profile).  
- **Bundle** : KnpU OAuth2 Client (client « google »).  
- Pas d’autre API externe pour la connexion ; tout passe par le flux OAuth2 standard et l’API « userinfo » Google.

---

## Récapitulatif des APIs et des variables

| API / Service        | Fichiers principaux                          | Variables .env                          |
|----------------------|----------------------------------------------|----------------------------------------|
| **OpenAI**           | `UserSummaryAiService`, `UserController::show` | `OPENAI_API_KEY`                       |
| **Symfony Mailer**   | `ForgotPasswordController`, `mailer.yaml`    | `MAILER_DSN`, `MAILER_FROM`            |
| **Mailtrap API**    | `SendMailCommand`                            | `MAILTRAP_API_TOKEN`, `MAILTRAP_INBOX_ID` |
| **reCAPTCHA v3**    | `ForgotPasswordFormType`, `karser_recaptcha3.yaml` | `RECAPTCHA3_KEY`, `RECAPTCHA3_SECRET` |
| **OAuth Google**    | `OAuthController`, `GoogleFacebookAuthenticator`, `knpu_oauth2_client.yaml` | `OAUTH_GOOGLE_CLIENT_ID`, `OAUTH_GOOGLE_CLIENT_SECRET` |

Ce document ne modifie aucun code ; il sert uniquement à comprendre où et comment chaque API est utilisée dans le projet.
