# AFK Amethyst

AFK Amethyst is a RuneLite plugin for Old School RuneScape amethyst mining. It provides a live indicator for the currently selected amethyst rock and a compact AFK overlay with session statistics.

## Features

### Standard features

- Tracks the selected amethyst wall object and its remaining mine range.
- Displays the remaining range above the selected rock while the mouse is over the game viewport.
- Displays an AFK overlay while the mouse is outside the game viewport.
- Shows an estimated mining countdown based on observed successful-mine intervals. The exact depletion threshold is random, so the countdown is an estimate rather than a guaranteed timer.
- Tracks amethyst mined, Mining XP gained, and Mining XP per hour for the current session.
- Accounts for Expert Mining Gloves when setting the initial remaining-mine range.

### Enhanced Amethyst Utilities

The optional **Enhanced Amethyst Utilities** setting is disabled by default. When enabled, it adds:

- Remaining inventory spaces.
- Session counters for amethyst arrowtips and dart tips crafted.
- A contextual reminder when the player is near amethyst rocks without a chisel in their inventory.

## Configuration

Open the RuneLite configuration panel and search for **AFK Amethyst**. Enable Enhanced Amethyst Utilities to show the optional utility information.

## Notes on tracking

Amethyst depletion is random. The plugin estimates time remaining from the player's observed successful mining pace and the remaining-mine range; it cannot know the exact hidden depletion roll in advance. Session statistics reset when the plugin is restarted.

## Issues and feedback

Please report bugs or feature requests in the [GitHub Issues](https://github.com/itsjustkenzosrs-source/AFK-Amethyst/issues) page.

## License

This project is licensed under the BSD 2-Clause License. See [LICENSE](LICENSE).
