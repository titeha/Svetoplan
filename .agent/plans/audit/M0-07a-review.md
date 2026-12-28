# Аудит M0-07a — vendor/almanac исходники

Коммит: `d70c5bb` · аудитор: планировщик · дата: 28.12.2026

## Что сделано правильно

- Submodule подключён: `.gitmodules` → `vendor/almanac` → `https://github.com/openwatersio/almanac`;
  исходники на месте (`kotlin/`, `fixtures/`, `LICENSE`, `NOTICE`, `typescript/package.json`).
- Черновик `docs/experiments/EXP-02.md` качественный: цель, шаги, эталон для smoke, пустые поля
  результатов — методика изложена без выдуманных цифр.

## Блокирующие замечания (REQUEST CHANGES)

1. **Нарушена зафиксированная ревизия almanac.** Submodule стоит на `5231d30` — коммит,
   созданный **исполнителем внутри submodule** («chore: add COMMIT marker»), а не на требуемом
   `5ad5f770f23d5f4443fea8e063566976c1f585fd` (тег v0.16.0). Это подрывает сам смысл vendor:
   зафиксированного чужого кода больше нет — родительский репозиторий ссылается на коммит,
   который существует только локально и не находится в апстриме.
2. **COMMIT-файл — в submodule.** По карточке `vendor/almanac/COMMIT` должен лежать в
   родительском репозитории (там, где tracked-файл родителя), а не в fork-истории almanac.
3. Локальный коммит в submodule нарушает правило «не править исходники almanac»
   (`02-TECH-SPEC.md` §4.1, карточка M0-07b).

## Что сделать (карточка M0-07a-fix)

1. В `vendor/almanac`: удалить локальный коммит `5231d30` и поставить `HEAD` на
   `5ad5f770f23d5f4443fea8e063566976c1f585fd` (tag v0.16.0): `git checkout 5ad5f77...`;
   убедиться, что `git status` чист и `git log -1` показывает `Prepare Almanac 0.16.0 (#130)`.
2. COMMIT-файл переместить в родительский репозиторий: `vendor/almanac/COMMIT` как **tracked-файл
   родителя** нельзя (путь занят submodule) — значит создать `vendor/almanac.meta/COMMIT`
   или `vendor/almanac-commit.txt` в корне: версия `v0.16.0`, SHA, URL, лицензия.
3. Зафиксировать submodule на правильном SHA: `git add vendor/almanac` в родителе, коммит.
4. Проверка: `git submodule status` показывает `5ad5f77` без `+`/`-`, рабочее дерево родителя чисто.

## Вердикт

**REQUEST CHANGES** — до исправления M0-07b не начинать (includeBuild должен опираться на
правильный SHA).
