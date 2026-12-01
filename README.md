# ArrowClickFX — Fabric 1.21.11

Красивый высокопроизводительный визуализатор кликов + система Action Points с автоматизацией.

## Требования (обязательно)

| Мод | Версия | Ссылка |
|-----|--------|--------|
| **Fabric Loader** | ≥ 0.18.2 | [fabricmc.net](https://fabricmc.net/use/) |
| **Fabric API** | ≥ 0.140.0+1.21.11 | [Modrinth](https://modrinth.com/mod/fabric-api) / [CurseForge](https://www.curseforge.com/minecraft/mc-mods/fabric-api) |
| **Cloth Config** | 21.11.x | [Modrinth](https://modrinth.com/mod/cloth-config) |
| Mod Menu (рекомендуется) | 17.x | [Modrinth](https://modrinth.com/mod/modmenu) |

> **Без Fabric API мод не запустится.** Это обязательная зависимость.

## Возможности

- Красивые анимированные стрелки при кликах (glow + ripple)
- 6 пресетов: Chaotic / Clean / Neon / Rainbow / Minimal / Cyber
- Action Points — точки, которые могут атаковать / ломать / ставить блоки
- Умный таргетинг (приоритет враждебным мобам)
- Object pooling + режим низкого FPS
- Полная настройка через Cloth Config + Mod Menu

## Клавиши

| Клавиша | Действие |
|---------|----------|
| `Right Shift` | Вкл/Выкл мод |
| `Right Ctrl` | Очистить всё |
| `Right Alt` | Следующий пресет |
| `Insert` | Добавить Action Point |
| `Delete` | Вкл/Выкл автоматизацию |

## Сборка через GitHub Actions (рекомендуется)

1. Создай репозиторий на GitHub
2. Залей все файлы из этой папки
3. Actions → **Build ArrowClickFX** → Run workflow
4. Скачай артефакт `ArrowClickFX-1.21.11`

## Локальная сборка

Нужен **JDK 21** и **Gradle 9.2+**:

```bash
gradle wrapper --gradle-version 9.2.0
./gradlew build
```

Готовый jar появится в `build/libs/`.

## Важно

Автоматизация предназначена **только для одиночной игры**.  
На серверах может нарушать правила. По умолчанию включена опция «Only in Singleplayer».

## Лицензия

MIT
