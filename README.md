# Pay Notify (Fabric, MC 1.21.4)

Client-side mod: plays a sound + toast + action bar message when a chat line matches a "someone paid you" pattern.

## Build
Requires JDK 21.
    gradle wrapper   (or use any Gradle 8.10+)
    ./gradlew build
Jar ends up in build/libs/paynotify-1.0.0.jar -> put in .minecraft/mods with Fabric Loader + Fabric API.

## Commands
/paynotify test    - fires a fake notification
/paynotify debug   - echoes every chat line so you can see the server's exact payment wording
/paynotify reload  - reload config/paynotify.properties

## Config
config/paynotify.properties -> edit `pattern` (Java regex, group 1 = sender, group 2 = amount)
if DonutSMP's payment message wording is different from the default.

## Build without installing anything (GitHub)
1. Create a free GitHub repo and upload everything in this folder (including the hidden .github folder).
2. Open the Actions tab -> the "build" run -> download the "paynotify-jar" artifact.
3. Unzip it and use paynotify-1.0.0.jar (NOT the -sources jar) in your mods folder.
