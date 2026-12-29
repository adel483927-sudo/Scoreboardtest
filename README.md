# Koisafish Underworld Commands (Minecraft 26.3)

A server-side Fabric addon for the existing Koisafish Underworld dimension mod. Falling below the Nether's build limit transfers players into the Underworld at the same X/Z, above its terrain, and resumes their fall. Players are automatically switched to Adventure mode inside the Underworld, preventing ordinary block placement and breaking. Their previous game mode is restored when they leave.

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

This repository builds only the server-side addon. It does not redistribute the original Underworld assets. The actual F3 coordinate display cannot be changed by a server-only mod; that requires client-side code, so this addon does not fake it with actionbar messages.

## Build

GitHub Actions runs `gradle build` using Java 25. The JAR is uploaded as a workflow artifact when the build succeeds.

Do not install an artifact on a live server until the build succeeds and it has been tested on a backup copy of the world.
