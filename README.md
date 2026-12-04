# AFK-Amethyst

A RuneLite plugin for Old School RuneScape amethyst mining.

## Planned features

- Session-only amethyst mined, Mining XP gained, and Mining XP per hour.
- Individual amethyst rock depletion and respawn timers.
- Equipment-aware tracking for relevant mining equipment and bonuses.
- Optional **Enhanced Amethyst Utilities** for inventory space and session arrowtip/dart tip production counters.
- Contextual chisel reminder when Enhanced Amethyst Utilities is enabled.

## Development

This project is based on the official [RuneLite example-plugin template](https://github.com/runelite/example-plugin) and follows the RuneLite Plugin Hub project structure.

Open the project in IntelliJ IDEA as a Gradle project. The development client can be launched with:

```bash
./gradlew run
```

The plugin is at an initial scaffold stage. Mining mechanics and statistics will be implemented and tested incrementally; rock timers will not be treated as accurate until depletion and respawn behavior has been verified in-game.
