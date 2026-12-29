# Koisafish Underworld Commands (Minecraft 26.3)

A server-side Fabric addon for the existing Koisafish Underworld dimension mod. Falling below the Nether's build limit transfers players into the Underworld at the same X/Z, above its terrain, and resumes their fall.

## Commands

- `/underworld help`
- `/underworld tp castle`
- `/underworld tp watchtower`
- `/underworld tp stables`
- `/underworld tp bridge_shrine`
- `/underworld tp ruins`
- `/underworld tp crystals`
- `/underworld tp forest`

The command searches the Underworld dimension for the nearest generated structure matching the selected structure tag. It does not use hard-coded coordinates.

## Dependencies

- Minecraft 26.3
- Fabric Loader 0.18.4 or newer
- Fabric API 0.170.0+26.3
- The existing Koisafish Underworld mod, which registers the `underworld:the_underworld` dimension and structure IDs

This repository builds only the command addon. It does not redistribute the original Underworld assets.

## Build

GitHub Actions runs `gradle build` using Java 25. The JAR is uploaded as a workflow artifact when the build succeeds.

Do not install an artifact on a live server until the build succeeds and it has been tested on a backup copy of the world.
