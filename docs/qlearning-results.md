# Comparaison du Q-learning en ligne

Ces mesures portent sur la version expérimentale locale avec apprentissage en ligne.
Les améliorations de la stratégie et la démonstration mentionnées ci-dessous restent à intégrer
à `integration-equipe` pour reproduire ces essais depuis cette branche.

## Protocole

`LearningComparisonDemo` compare les feux classiques, la stratégie adaptative et le Q-learning
en ligne sur le même carrefour, pour une heure simulée et un pas de 0,1 s. Les débits de base
sont de 0,24, 0,32 et 0,40 véhicule par seconde. Les entrées Nord/Sud ont un poids trois fois
supérieur aux entrées Est/Ouest. Les incidents aléatoires sont désactivés par défaut.
Chaque mode repart de la même graine. L'attente moyenne est calculée par véhicule apparu,
y compris les véhicules encore en circulation à la fin de l'heure.

Pour reproduire la mesure depuis la racine du projet avec Java 25 et Maven

```powershell
mvn compile
foreach ($seed in 42, 7, 91, 123) {
    java -cp target/classes com.smarttraffic.simulation.demo.LearningComparisonDemo $seed 3600
}
```

## Résultats

Attente moyenne en secondes. Un gain positif indique une baisse de l'attente par rapport
au classique. Le gain est calculé par (classique − Q-learning) / classique.

| Graine | Trafic | Classique | Adaptatif | Q-learning | Gain Q / classique |
|---:|---|---:|---:|---:|---:|
| 42 | Fluide | 12,34 | 15,14 | 15,12 | −22,5 % |
| 42 | Dense | 76,78 | 20,57 | 21,39 | +72,1 % |
| 42 | Très dense | 295,07 | 170,67 | 170,67 | +42,2 % |
| 7 | Fluide | 12,56 | 16,07 | 15,96 | −27,0 % |
| 7 | Dense | 53,88 | 22,42 | 22,42 | +58,4 % |
| 7 | Très dense | 345,45 | 218,08 | 218,08 | +36,9 % |
| 91 | Fluide | 13,16 | 15,17 | 15,20 | −15,6 % |
| 91 | Dense | 124,55 | 22,65 | 23,06 | +81,5 % |
| 91 | Très dense | 366,15 | 206,54 | 206,17 | +43,7 % |
| 123 | Fluide | 13,63 | 15,28 | 15,31 | −12,3 % |
| 123 | Dense | 31,29 | 22,33 | 22,28 | +28,8 % |
| 123 | Très dense | 349,54 | 206,19 | 236,78 | +32,3 % |

Sur la graine 42, la version précédente du Q-learning donnait 15,43 s, 56,34 s et
422,42 s respectivement. La nouvelle version réduit ces trois valeurs dans cet essai.
Elle reste proche du mode adaptatif dans plusieurs scénarios, avec une dégradation notable
en trafic très dense pour la graine 123. En trafic fluide, le mode classique reste meilleur
sur les quatre graines. Ces essais ne démontrent pas un gain général du Q-learning sur
l'adaptatif. Les nombres d'arrivées et de véhicules actifs affichés par la démonstration
complètent la moyenne d'attente.

## Fonctionnement

La durée adaptative fournit la référence. L'agent peut conserver cette durée ou la raccourcir
de cinq secondes au maximum, dans les limites de 15 à 45 secondes. Le raccourcissement est
autorisé lorsque la demande de l'axe opposé atteint au moins 80 % de celle de l'axe courant.
Les priorités d'urgence et la protection contre l'attente excessive restent actives.

Les observations représentent l'axe courant et l'axe opposé. Les nombres de véhicules sont
regroupés par tranches de cinq et les attentes maximales par tranches de quinze secondes,
avec saturation des catégories. Les deux orientations partagent ainsi les mêmes valeurs Q.
La récompense en ligne est la diminution du temps d'attente cumulé, divisée par un plus
la somme des attentes avant et après la transition. L'exploration vaut 0,08, le taux
d'apprentissage 0,1 et le facteur d'actualisation 0,7. Les décisions non appliquées ou
interrompues par une priorité ne sont pas créditées.

La table reste en mémoire pendant la simulation et repart de zéro au redémarrage. Une
évaluation sur davantage de scénarios et un entraînement indépendant restent utiles avant
de retenir cette stratégie pour un usage réel.
