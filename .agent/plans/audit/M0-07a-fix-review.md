# Аудит M0-07a-fix — submodule almanac на v0.16.0

Коммит: `3995b6a` · аудитор: планировщик · дата: 28.12.2026

## Проверено

- `git submodule status` → `5ad5f770f23d5f4443fea8e063566976c1f585fd vendor/almanac (5ad5f77)` без `+`/`-`;
  `git -C vendor/almanac log -1` → `Prepare Almanac 0.16.0 (#130)`; локальный коммит `5231d30`
  больше не используется; `git -C vendor/almanac status --porcelain` пуст — исходники almanac не тронуты.
- Метаданные ревизии — `vendor/almanac.meta/COMMIT` в родительском репозитории (путь отличается от
  предложенного в карточке `vendor/almanac-commit.txt`, но это равнозначно и чище; EXP-02 обновлён).
  Содержимое: версия v0.16.0, SHA, URL, MIT — совпадает.
- `docs/experiments/EXP-02.md` обновлён под новое расположение метаданных.
- Других изменений нет.

## Вердикт

**APPROVE** — M0-07a закрыт. Дальше: карточка **M0-07b** (includeBuild + smoke `sunAltAz`),
исполнитель Ornith-1.5-35B-A3B; при блокере — эскалация на 122B (см. карточку).
