# Scolaria — rapport de revue de securite

Date : 2026-12-13. Perimetre : backend Spring Boot 3.4, frontend Angular 19.2,
schema PostgreSQL 17 (V1__init.sql + V2__seed_demo.sql). Methodologie : revue
du code, des configurations et des migrations, confronter chaque exigence du
cahier des charges a une implementation verifiable (101 tests unitaires,
44 tests d'integration HTTP executes contre l'application reellement demarree).

## 1. Exigences verifiees et conclusions

| Exigence | Mise en oeuvre | Verdict |
| --- | --- | --- |
| Aucun secret en dur | Tout passe par variables d'environnement ; `.env.example` documente ; `JWT_SECRET` exige au moins 32 caracteres (demarrage refuse sinon) | Conforme |
| Swagger seulement en dev | `SPRINGDOC_ENABLED` desactive par defaut ; endpoints 404 hors dev | Conforme |
| Actuator protege | `/actuator/**` role ADMIN uniquement | Conforme |
| JWT access + refresh, roles | Access 15 min (HS256), refresh 30 jours : hex 64 aleatoire, stocke uniquement en SHA-256, rotation, famille UUID | Conforme |
| Anti-IDOR parent/enfant | PerimetreAccesService centralise ; 404 uniforme « Ressource introuvable. » | Conforme (tests + smoke) |
| Validation double | Bean Validation cote Spring + validations metier (0-20 pas 0,25, coef 0,5-5) + validation temps reel cote Angular | Conforme |
| Rate limiting login | 10 echecs / 5 min / (email, IP), reponse 429 + `Retry-After` ; reinitialisation au succes | Conforme (test 429) |
| CORS restreint | Liste d'origines par variable, credentials desactives | Conforme |
| Revue securitaire par les findings | Les 3 anomalies ci-dessous ont ete corrigees avant livraison | Conforme |

## 2. Anomalies decouvertes puis corrigees

1. **Critique — revocation de famille perdue.** La revocation de la famille de
   refresh tokens, executee dans la transaction de la requete, etait ROLLBACK
   lorsque l'exception metier 401 etait levee : un voleur pouvait reutiliser un
   ancien jeton sans provoquer la revocation. Correction : revocation dans une
   transaction `REQUIRES_NEW` dediee, verifiee par test unitaire et par le smoke
   test « famille revoquee → 401 ».
2. **Majeure — emails de compte faussement tronques.** Le generateur de donnees
   retirait les accents APRES avoir supprime les caracteres non `a-z`, ce qui
   produisait `lo.durand@...` au lieu de `leo.durand@...` (et `amlie.rousseau@...`).
   Correction de l'ordre des operations et regenerations des seeds.
3. **Majeure — parametre manquant repondu en 500.** `MissingServletRequestParameterException`
   n'avait pas de gestionnaire : un bulletin demande sans `periodeId` renvoyait 500.
   Correction : gestionnaires dedies (400, messages francais), teste par smoke test.

## 3. Defense en profondeur en place

- Stockage des refresh tokens haches (SHA-256) : une fuite de la base ne permet
  pas de rejouer les jetons.
- Sessions sans etat, CSRF inapplicable (aucun cookie d'authentification).
- En-tetes : `X-Content-Type-Options`, `X-Frame-Options: DENY`, `Cache-Control: no-store`
  sur les erreurs d'authentification ; CSP stricte cote nginx (compose).
- Comptes desactivables (`actif=false`) : connexion et rafraichissement refuses.
- Journal d'audit : connexions, echecs, creations/modifications/suppressions,
  changement de mot de passe, avec IP (X-Forwarded-For pris en compte).
- Suppression en cascade maitrisee (eleves → notes ; utilisateur → jetons).

## 4. Limites connues et recommandations

- Le limiteur de debit est en memoire : en production multi-instances, le
  remplacer par un compteur partage (Redis) pour un quota global.
- Prevoir la rotation de `JWT_SECRET` par double cle (validation pendant une fenetre).
- Ajouter un test automatise du CSP nginx (image Docker) dans la CI.
- Les mots de passe de demonstration sont publics : ne jamais reutiliser ces
  comptes avec ce mot de passe hors environnement de demonstration.
