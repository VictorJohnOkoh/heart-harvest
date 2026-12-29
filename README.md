# Heart Harvest

A small NeoForge mod for Minecraft 26.3, made to sit next to OreSpawn Revival. Every mob you kill earns you a share of its hearts for good.

Download it from the [latest release](https://github.com/VictorJohnOkoh/heart-harvest/releases/latest) and put the `.jar` in your `mods` folder. In multiplayer, the server and every player need it.

## Earning hearts

A mob gives half a heart for every 100 hearts it had, and progress carries over between kills.

| Mob | Its hearts | You earn |
| --- | --- | --- |
| Zombie | 10 | 1/20 of a heart, so ten zombies give half a heart |
| Wither | 150 | 3/4 of a heart |
| Anything with 400 hearts or more | 400+ | 2 hearts, the most a single mob gives |

- The mob's maximum health counts, not what it had left when you hit it.
- Kills are credited like experience: arrows, fire and tamed animals count as yours.
- New hearts arrive full, appear in steps of half a heart, and stay with you when you die.
- It works on mobs from any mod.

## The health bar

The bar is always one row of ten hearts tall. The number to its left is the row you are on. Each row is the normal Minecraft heart in its own colour: red, orange, green, turquoise, blue, purple, pink, white, grey, then red again. None of them is close to the black of wither or the olive of poison.

Lose hearts and the colour of the row beneath shows through. Lose all ten and the number goes down by one. Healing does the same in reverse.

![The health bar in every state](https://raw.githubusercontent.com/VictorJohnOkoh/heart-harvest/pictures/health-bar.png)

The hearts are recoloured from whatever resource pack you use, hardcore hearts included.

Poison, wither and freezing recolour the row that they are eating into, and golden absorption hearts sit on a line above.

## Building

Needs Java 25. `./gradlew build` puts the mod in `build/libs`.

- `./gradlew runClient` starts the game with the mod.
- `./gradlew runGameTestServer` checks the rules for earning hearts.
- `./gradlew runClientTest` photographs the health bar in every state, into `build/clientTest/screenshots`.

The numbers are at the top of [`Hearts.java`](src/main/java/dev/crazycraft/heartharvest/Hearts.java), the colours at the top of [`ColouredHearts.java`](src/main/java/dev/crazycraft/heartharvest/ColouredHearts.java).

To release a version, set `mod_version` in `gradle.properties`, describe it in `CHANGELOG.md`, and publish a release on GitHub with a tag such as `v0.1.2`. A few minutes later the workflow adds the jar and the notes to it.
