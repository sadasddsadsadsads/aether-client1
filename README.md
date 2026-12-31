# Aether Client

A client-side Fabric mod for Minecraft 1.21.11.

## Build

Requires JDK 21. Run:

```sh
./gradlew build
```

The distributable mod is `build/libs/aether-client-1.1.0.jar`. Do not use the
`-dev.jar`; the plain JAR is remapped for installation in a Fabric profile.
GitHub Actions builds and publishes that JAR as the `aether-client-1.1.0`
workflow artifact.

## Use

In game, run `/aether list` to see the modules and `/aether toggle <module>` to
enable or disable one. Module names can be tab-completed. Press Right Shift to
open the clickable module menu; the key can be changed in Controls.

Optional staff names can be added, one per line, to
`.minecraft/config/aether-staff.txt`.