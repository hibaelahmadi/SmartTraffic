# 🚦 SmartTraffic

## Présentation
SmartTraffic est un projet académique de simulation et de gestion intelligente du trafic routier, développé en Java avec une interface JavaFX.

![Simulation](docs/simulation.png)

## Objectifs
* Simuler la circulation routière.
* Optimiser la gestion des feux de signalisation.
* Réduire la congestion et les temps d'attente.
* Gérer la priorité des véhicules d'urgence.

## Fonctionnalités
* Simulation d'un carrefour avec voitures, bus et ambulances.
* Feux en mode classique (durées fixes) ou intelligent (adaptatif).
* Démarrage, pause, réinitialisation et vitesse x1, x2 ou x5.
* Accidents (voie fermée 60 s) et travaux (vitesse divisée par deux pendant 120 s).
* Indicateurs en direct, comparaison graphique des deux modes et export CSV.

## Technologies
Java 25 ou plus récent, Maven, JavaFX, JUnit, Git et GitHub.

## Installation
```
git clone https://github.com/hibaelahmadi/SmartTraffic.git
cd SmartTraffic
mvn clean compile
```

## Utilisation
```
mvn javafx:run
```
Cliquer sur **Démarrer**. Pour ajouter un incident, cliquer sur le bouton correspondant puis sur une voie.

## Tests
```
mvn test
```

## Résultats
Attente moyenne sur 1 h simulée (graine 42, axe Nord/Sud 3 fois plus chargé) :

| Trafic | Classique | Intelligent | Évolution de l'attente |
|---|---|---|---|
| Fluide | 12,3 s | 15,1 s | +23 % |
| Dense | 76,8 s | 20,6 s | -73 % |
| Très dense | 295,1 s | 170,7 s | -42 % |

Le mode intelligent est nettement meilleur en trafic chargé, mais moins bon en trafic fluide.

![Comparaison en trafic dense](docs/comparaison.png)

## Incidents

### Accident
Un accident ferme la voie choisie pendant 60 secondes. La voie s'affiche en rouge et les véhicules qui l'empruntent s'arrêtent.

![Accident sur une voie](docs/accident.png)

### Travaux
Des travaux réduisent de moitié la vitesse sur la voie pendant 120 secondes. La voie s'affiche en orange et la circulation y reste possible, mais plus lente.

![Travaux sur une voie](docs/travaux.png)

## Limites actuelles
* La ville simulée est un carrefour unique, sans itinéraire de contournement.
* Pas de chargement de carte depuis un fichier, ni de bâtiments ou de parkings.

## Organisation du projet
Équipe de sept membres : chacun développe son module sur une branche dédiée, intégrée par pull request.

| Module | Package |
|---|---|
| Ville et routes | `model.city` |
| Véhicules | `model.vehicle` |
| Feux classiques | `model.light` |
| Feux intelligents | `ai`, `intelligent` |
| Moteur et statistiques | `simulation` |
| Événements et itinéraires | `simulation.events`, `model.routing` |
| Interface JavaFX | `view`, `controller` |
