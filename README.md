# Craft Control

A server-side Fabric mod for running administrator-configured scripts from Minecraft.
It targets Minecraft 26.2 with Java 25; later versions may require an update to
Fabric API or the mod.

## Installation and configuration

Install Fabric Loader and Fabric API for your server version, then put the mod
JAR in the server's `mods` directory. Create `config/craft-control.properties`
in the server directory, with one name and absolute executable path per line:

```properties
backup=/home/minecraft/scripts/backup.sh
```

The file is read each time a command is run, so changes do not require a restart.
Names may contain letters, numbers, underscores, and hyphens. Scripts must be
executable files (for example, a shell script with a shebang and execute
permission). Paths containing Windows backslashes need to be escaped as `\\`
in the properties file. No scripts are enabled by default.

Only trusted administrators should be able to modify the configuration and
scripts: they run with the server process's operating-system permissions and
working directory. The mod does not pass player input as arguments or invoke a
shell itself. Only one script can run at a time; its standard output and error
go to the server log. Scripts should not depend on interactive input.

## Commands

Operators with permission level 4 (and the server console) can use:

- `/craftcontrol run backup` — start the configured `backup` script.
- `/craftcontrol status` — check whether a script is running.

The initiating operator is notified when the script exits, and its exit code is
also logged. A backup script is responsible for making a consistent backup:
the mod does not save, pause, or copy the world itself.

## Building

With JDK 25 installed, run `./gradlew build`. The mod JAR is in `build/libs/`.
