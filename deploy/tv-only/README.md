# OTTix TV Only

Proyecto Gradle aislado para compilar solo Android TV.

## Que incluye

- `:app-tv`
- `:domain`
- `:data`
- `:core-network`

No incluye `:app` mobile ni `feature/*` mobile.

## Como abrir en Android Studio

1. `File -> Open...`
2. Selecciona la carpeta `tv-only`
3. Espera el Gradle Sync
4. Ejecuta la variante `app-tv` en el emulador/dispositivo TV

## Notas

- Este aislamiento evita que un error de configuracion en `:app` mobile bloquee el build de TV.
- El APK final de TV se genera desde `:app-tv`, por lo que no arrastra automaticamente la app mobile.
