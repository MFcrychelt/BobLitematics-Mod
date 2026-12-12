# BobLitematics — клиентский мод

Fabric-мод для **Minecraft 26.3**, который синхронизирует серверные `.litematic`-схемы и слои с Litematica. Добавляет удобную загрузку схем прямо из меню игры и фоновую передачу на сервер.

## Скачать

- **Последний релиз:** [GitHub Releases](https://github.com/MFcrychelt/BobLitematics-Mod/releases/latest)
- **Артефакт:** `MineCavernLitematicaSync-4.0.0.jar`
- **Прямая копия в репозитории:** [`dist/MineCavernLitematicaSync-4.0.0.jar`](dist/MineCavernLitematicaSync-4.0.0.jar)

## Требования

- Minecraft `26.3`
- Fabric Loader `>= 0.19.5`
- Fabric API
- MaLiLib `>= 0.30.3`
- Litematica `>= 0.29.2`

Мод не обязателен для игры на сервере: без него работают GUI, склады, квесты и награды. Он нужен для автоматической синхронизации схем и слоёв.

## Установка

1. Установите Fabric Loader и Fabric API.
2. Положите `MineCavernLitematicaSync-4.0.0.jar` в `.minecraft/mods/`.
3. Установите Litematica и MaLiLib.
4. Запустите Minecraft.

## Сборка

Нужен JDK 25 и Gradle 9.x. Соберите Litematica 0.29.2 для 26.3 и положите jar в `libs/`:

```bash
mkdir -p libs
# libs/litematica-fabric-26.3-0.29.2.jar
gradle build
```

Готовый jar: `build/libs/MineCavernLitematicaSync-4.0.0.jar`.

## Документация

- [Полная документация Bob Litematics](DOCUMENTATION.md)

## Серверный плагин

- [BobLitematics-Plugin](https://github.com/MFcrychelt/BobLitematics-Plugin)

## Лицензия

MIT — см. [LICENSE](LICENSE).
