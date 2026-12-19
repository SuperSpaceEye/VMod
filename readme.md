[Modrinth](https://modrinth.com/mod/vmod) | [Curseforge](https://www.curseforge.com/minecraft/mc-mods/vmod/files/all?page=1&pageSize=20)

# How to build

1) If you have git - "git clone --recurse-submodules https://github.com/SuperSpaceEye/VMod". If you don't, then make sure that "Valkyrien-Ship-Schematics" exists, and has stuff.
2) Go to "Valkyrien-Ship-Schematics" folder, and run ".\gradlew build"
3) Go back to VMod top folder, and run either ".\gradlew forge:build" OR ".\gradlew fabric:build"
4) Grab built mod from "forge/build/libs/VMod-Forge-..." or "fabric/build/libs/VMod-Fabric-..."