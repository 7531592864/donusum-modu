# Shape Shifter 26.3

Minecraft 1.21.1 + Fabric mod.

## Controls

| Key | Action |
|---|---|
| G | A bakılan canlıya veya bloka dönüşür |
| V | Şu anki formun özel yeteneğini kullanır |
| X | İnsan formuna döner |
| H | Oyun içi kısa tuş yardımını gösterir |

## Commands

- `/morph entity <entity-id>`
- `/morph block <block-id>`
- `/morph ability`
- `/morph revert`
- `/morph status`

## Build

GitHub Actions builds the mod with JDK 25 on every push and pull request. The
finished jar is attached to the run as the `shape-shifter-26.3` artifact.
To build locally, use JDK 25:

```bash
JAVA_HOME=/path/to/jdk25 ./gradlew build
```

The output jar is in `build/libs/`.
