# Minecraft Helper 1.2.4 — clean source project

Minecraft 1.20.1 / Forge 47.4.20 / Java 17.

## IMPORTANT: replace the old repository contents

This archive is intentionally flattened: `.github`, `build.gradle`, `src`, and the other project files are at the archive root.

1. Download and extract this ZIP on your computer.
2. Open your GitHub repository `helper-mod`.
3. Remove the old project files from the repository root, including the old `src` directory and `.github/workflows/build.yml`.
4. Upload the **contents inside** this extracted folder directly into the repository root. Do not upload the enclosing `MinecraftHelper-1.2.4-clean` folder as a nested folder.
5. Commit the changes to the `main` branch.
6. Open Actions and select **Build Minecraft Helper 1.2.4 CLEAN**.
7. The workflow must pass both source audit and final JAR audit. Download only the artifact named `MinecraftHelper-1.2.4-CLEAN-Forge-1.20.1`.

## What the workflow checks

- Runs a fresh `clean build`.
- Fails if robot implementation or registry references remain in `src/main`.
- Fails if the produced JAR contains robot classes, texture/resource names, or registry strings.
- Fails if the JAR metadata is not version 1.2.4.
- Uploads the artifact only after all checks pass.

A green Gradle build alone is not enough: the final JAR audit must also pass.
