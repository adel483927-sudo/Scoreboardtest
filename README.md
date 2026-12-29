# Koisafish Underworld (Minecraft 26.3)

This repository contains the server-side Fabric addon and is being migrated toward a single-JAR Underworld package.

## Current addon mechanics

- Nether-bottom fall transfer into `underworld:the_underworld`
- Adventure mode while inside the Underworld, with previous mode restoration
- `/underworld help` and `/underworld tp <place>`
- Optional Carpet-based forest memorial fake players

## Build target

- Minecraft 26.3
- Java 25
- Fabric Loader 0.18.4+
- Fabric API 0.170.0+26.3
- Gradle 9.x

The JAR is server-side. A server-only mod cannot alter the client's actual F3 coordinate display.

## Bundle integration status

The required dimension-type JSON and pack metadata have now been added to the mod resources. The full Koisafish Underworld v13 resource set is **not yet fully present in this GitHub repository**. The source archive includes additional dimension, biome, worldgen, structure, function, and loot resources, including binary structure templates. Until every required resource is integrated and the Minecraft 26.3 server successfully loads the dimension, this repository must not be treated as a completed standalone replacement for the original datapack/mod.

Carpet is optional for the main addon and required only for the fake-player memorial feature.

## Testing

GitHub Actions builds the JAR on pushes using Java 25. A successful compile is not the same as a successful in-game test. Test on a backup world before installing on the live server.
