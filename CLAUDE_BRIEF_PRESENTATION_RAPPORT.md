# Brief pour Claude — présentation et rapport LogSentinel

## Mission

À partir du dépôt LogSentinel, produire en français :

1. une présentation de soutenance de **10 diapositives exactement** ;
2. un rapport de projet complet, cohérent avec la présentation.

Livrables attendus : `LogSentinel_Presentation.pptx` et `LogSentinel_Rapport.docx`. Ajouter une version PDF du rapport si les outils disponibles le permettent. Enregistrer les livrables dans un dossier `livrables/` à la racine du dépôt, sans modifier le code de l’application.

## Sources et référence visuelle

- Lire le `README.md`, le code source, les tests, les migrations et les fichiers de démonstration avant de rédiger.
- Présentation de référence à consulter localement :
  `C:\Users\Oussa\OneDrive\Bureau\EMSI\4IIR_G12\Csharp\Oussama_Oulini_Safouane_Naim_Projet_.Net_4IIR_G12\MealWise_Presentation.pptx`
- Cette présentation MealWise est un **exemple de structure et de style seulement**. En reprendre éventuellement la hiérarchie visuelle, le rythme et la mise en page, mais ne copier ni son texte, ni ses images, ni ses données, ni ses éléments propres à MealWise.
- Les noms de l’équipe, de l’encadrant et les informations institutionnelles doivent être vérifiés. Utiliser des champs `[À compléter]` plutôt que d’inventer.

## Structure obligatoire des 10 diapositives

Respecter les parties communiquées par l’étudiant : **Introduction ; Contexte général du projet ; Étude générale du projet ; Outils de travail ; Démonstration ; Conclusion et perspectives.**

Adapter la séquence de la présentation de référence ainsi :

1. **Introduction** — LogSentinel, intitulé du projet, équipe/groupe/encadrant à confirmer, objectif en une phrase.
2. **Plan de la présentation** — contexte/problématique, objectifs/périmètre, conception/architecture, outils, fonctionnalités/défis, démonstration, conclusion.
3. **Contexte général et problématique** — journaux dispersés, difficulté de repérer et suivre les événements suspects ; distinguer clairement le besoin traité.
4. **Objectifs et périmètre** — utilisateurs, besoins fonctionnels, limites actuelles ; préciser que le système analyse des fichiers de logs importés et ne collecte pas les logs en continu.
5. **Architecture et conception** — schéma fidèle au code : navigateur (JSP/CSS/JavaScript) → servlets → services → DAO/JPA/Hibernate → PostgreSQL ; parser/règles de détection ; migrations Flyway ; Ollama facultatif.
6. **Outils et environnement technique** — Java 17, Maven, Jakarta Servlet/JSP, Tomcat 10.1, Hibernate/JPA, PostgreSQL, Flyway, Docker Compose, JUnit/Mockito, Ollama.
7. **Fonctionnalités et implémentation** — authentification ADMIN/ANALYST, import SSH et Apache/Nginx, trois familles de règles, incidents, tableau de bord, recherche/export, IA facultative.
8. **Défis techniques et solutions apportées** — formats de logs hétérogènes → parseurs dédiés ; volume d’événements et doublons → règles/seuils et regroupement par IP/règle/fenêtre ; suivi d’enquête → attribution, statuts, notes et historique ; sécurité → rôles, CSRF, validation et sorties échappées ; IA → locale, bornée, consultative et sans action automatique. Présenter ces points comme des choix et défis de conception vérifiables, pas comme des témoignages inventés.
9. **Démonstration** — scénario concret : connexion admin → import de `samples/auth.log` ou `samples/access.log` → règle déclenchée et incident → connexion analyste → détail, note, progression/résolution ; montrer le bouton de triage Ollama si le service est disponible.
10. **Conclusion et perspectives** — bilan fondé sur les fonctionnalités réellement présentes et les tests ; limites ; perspectives (collecteur/agent ou ingestion continue, nouveaux formats, supervision/alerting, amélioration de l’évaluation de l’IA).

## Faits vérifiés à utiliser

- LogSentinel est une application de **signalement et de suivi d’incidents de sécurité** (projet EMSI #27).
- Les journaux sont **importés manuellement** ; les formats traités sont les journaux d’authentification SSH et les journaux d’accès Apache/Nginx. L’application n’est pas actuellement un agent de surveillance temps réel d’une VM.
- Les trois types de détection implémentés sont : seuil/compte d’événements, IP bloquée et URL sensible.
- Les règles peuvent créer des incidents, regrouper des détections répétées par source/règle/fenêtre temporelle, puis assigner l’incident à l’analyste actif le moins chargé.
- Rôles : `ADMIN` et `ANALYST`. Les analystes voient les incidents qui leur sont assignés ; l’administrateur gère les utilisateurs, les règles, les imports et les réaffectations.
- Workflow : `OPEN` → `IN_PROGRESS` → `RESOLVED`. Un incident CRITICAL doit passer par `UNDER_REVIEW` par un administrateur ; une note d’enquête est requise pour la résolution.
- Le tableau de bord présente des indicateurs et graphiques sur les incidents, sévérités, sources IP, règles déclenchées et journaux.
- Exports CSV/PDF, filtres/recherche, validation des données, historique d’incident et notes d’enquête sont présents.
- Le triage Ollama est facultatif et déclenché par l’utilisateur depuis le détail d’un incident : résumé + suggestions d’enquête. Le modèle ne modifie pas l’incident et le résultat n’est pas enregistré. Les données d’incident et jusqu’à 20 descriptions d’événements sont envoyées à l’instance Ollama configurée.
- Une requête de bout en bout avec Ollama `llama3.2:3b` a répondu avec succès (HTTP 200) et produit un résumé et trois suggestions. Présenter cela comme un essai de démonstration, pas comme une garantie de qualité ou de précision du modèle.
- Dernière vérification complète du projet : `spotless:check verify` a réussi avec **120 tests, 0 échec, 0 erreur, 0 test ignoré**. Ne pas transformer ce chiffre en taux de couverture ou en mesure de performance.
- Le jeu de démonstration prévoit cinq comptes (dont un désactivé), six règles et douze incidents ; vérifier les scripts de seed si un chiffre détaillé ou une répartition par statut est présenté.
- Protection présente : BCrypt, contrôle des rôles dans les filtres et services, CSRF, renouvellement de session à la connexion, CSP, validation, échappement des vues, erreurs sans détails internes et protection CSV contre les formules.

## Consignes de qualité pour les deux livrables

- Tout rédiger en **français clair et naturel**, avec vocabulaire technique expliqué à l’oral.
- La présentation doit rester lisible : une idée principale par diapositive, peu de texte, schémas/tableaux simples, notes orales si possible. Inclure les numéros de diapositives.
- Le rapport doit développer les mêmes idées avec : résumé, introduction, contexte/problématique, objectifs et périmètre, acteurs/besoins, conception et architecture, technologies, réalisation, défis/solutions, sécurité, tests/résultats, guide de démonstration, limites, perspectives, conclusion et références aux fichiers/sources du dépôt.
- Créer des schémas originaux et des captures d’écran réelles et anonymisées si l’application est disponible. Ne jamais fabriquer de capture, d’utilisateur, de résultat de test ou de mesure.
- Ne pas inclure de mot de passe, secret, contenu de `.env`, donnée personnelle ou log sensible dans les livrables.
- Ne pas prétendre que le système surveille une VM en direct, bloque automatiquement une attaque, ou que l’IA prend des décisions. Les règles déclenchent des incidents ; les humains enquêtent ; l’IA fournit seulement des suggestions.
- Distinguer les faits vérifiés, les choix de conception et les perspectives. Toute statistique supplémentaire doit être calculée depuis le dépôt ou identifiée explicitement comme donnée de démonstration.
- Relire les deux livrables ensemble : mêmes noms, mêmes chiffres, mêmes limites et exactement 10 diapositives dans la présentation.
