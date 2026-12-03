# Patho aviaires

Application Android native (Kotlin + Jetpack Compose + Room SQLite) 100 % hors-ligne dédiée à la pathologie aviaire.

## Fonctionnalités
- **Signes d'appel avec photos** : Création et classification des signes cliniques avec galeries photos locales.
- **Relation Plusieurs-à-Plusieurs (N:M)** :
  - Un signe d'appel peut mener à plusieurs variants.
  - La sélection simultanée de plusieurs signes d'appel classe les variants par pertinence (nombre de signes concordants).
- **Approfondissement continu** : Chaque variant intègre l'étiologie probable, l'âge cible, les lésions nécropsiques, les recommandations d'élevage/biosécurité, les traitements/protocoles associés, les photos et les références bibliographiques ou cas terrain.
- **Compilation APK automatique** : Intégration GitHub Actions incluse (`.github/workflows/android-apk.yml`) pour générer l'APK directement depuis GitHub.
