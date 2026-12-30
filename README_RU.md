# Old Friend — хоррор-мод (Forge 1.20.1)

## Как собрать oldfriend.jar
1. Установи **JDK 17**.
2. Скачай **Forge MDK 1.20.1** (files.minecraftforge.net, версия 47.x) и распакуй.
3. В папке MDK удали её `src`, скопируй сюда `src` из этого архива.
4. Замени `gradle.properties` на мой (если в твоём MDK другая `forge_version` - оставь свою).
5. Запусти `gradlew build` (Windows: `gradlew.bat build`).
6. Готовый файл: `build/libs/oldfriend-1.0.jar`. Переименуй в `oldfriend.jar` и положи в `mods`.

## Как играть / проверять
- Ночь №3 (день >= 2): ложишься спать, через пару секунд глитчи, друг у кровати, два сообщения, исчезает.
- Следующий сон -> шахта (дом друга), потом белый портал -> коридор -> белый портал -> проснулся дома.
- Поймали -> скример, просыпаешься в кровати, следующую ночь спать нельзя.
- Тест-команды (нужен OP): `/oldfriend stage 0-3`, `/oldfriend dream 1|2`, `/oldfriend wake`.

## Что подкручивать
- Скорость друга: `setChaseSpeed(...)` в DreamManager / `chaseSpeed` в FriendEntity (0.1 = шаг игрока, 0.13 = бег).
- День первого события: `FIRST_EVENT_DAY` в DreamManager.
- Тексты сообщений: метод `friendSay(en, ru)` в DreamManager.
- Размер шахты: `N` в DreamBuilder. Звуки/текстуры: `src/main/resources/assets/oldfriend`.
