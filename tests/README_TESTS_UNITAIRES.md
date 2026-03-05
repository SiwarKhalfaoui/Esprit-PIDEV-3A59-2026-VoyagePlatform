# Tests unitaires – Module User (workshop)

## Règles métier validées

| N° | Règle métier | Test associé |
|----|----------------|-------------|
| 1 | Le nom de l'utilisateur est obligatoire | `testUserWithoutName` |
| 2 | L'email doit être valide | `testUserWithInvalidEmail` |
| 3 | Le mot de passe doit contenir au moins 6 caractères | `testUserWithShortPassword` |

## Structure

```
src/Service/UserValidator.php   → Service métier (validation)
tests/Service/UserValidatorTest.php → Tests unitaires
```

## Exécution des tests

À la racine du projet :

```bash
php bin/phpunit tests/Service/UserValidatorTest.php
```

Ou tous les tests :

```bash
php bin/phpunit
```

**Prérequis :** extension PHP `mbstring` activée dans `php.ini` (sinon PHPUnit refuse de démarrer).

---

## Test avant / après optimisation

### 1. Avant optimisation

1. Implémenter le service métier (`UserValidator`) et les tests (`UserValidatorTest`).
2. Exécuter les tests une première fois :
   ```bash
   php bin/phpunit tests/Service/UserValidatorTest.php
   ```
3. Noter le résultat (ex. « 4 tests, 4 assertions, OK »).  
   → C’est la **baseline** : le comportement attendu est validé.

### 2. Après optimisation

1. Modifier / refactoriser le service (par ex. extraire des méthodes, utiliser le composant Validator, etc.).
2. Réexécuter exactement les mêmes tests :
   ```bash
   php bin/phpunit tests/Service/UserValidatorTest.php
   ```
3. Les tests doivent **tous passer encore**.  
   → Si c’est le cas, l’optimisation n’a pas cassé les règles métier.

### 3. Intérêt

- **Avant** : les tests définissent et vérifient le comportement correct.
- **Après** : les mêmes tests prouvent que l’optimisation préserve ce comportement (régression évitée).

En résumé : on fait un test **avant** l’optimisation pour avoir une baseline verte, puis on relance les tests **après** pour s’assurer que tout reste vert.
