---
description: Build the tool's APK (finished or work in progress) as [toolName]-[version]-[commit].apk in .context/apk or ~/Downloads, optionally after every commit in this session
---

Build an APK of this tool and give it a clear name. It may be a finished milestone or work in
progress. Either way it gets the same name format and the same steps.

## 1. Ask first, before anything else

If auto-build is already on in this session (see "Auto-build after each commit" below), skip
the question and reuse the folder I picked then. Otherwise, before reading files, running git
or starting Gradle, ask me with **one** `AskUserQuestion` call holding two questions:

1. "Where should the APK go?"
   - `.context/apk`: "In this worktree's .context/apk folder (gitignored)"
   - `~/Downloads`: "In my Downloads folder"
2. "Build a new APK after every commit in this session?"
   - `No, just this once`
   - `Yes, after every commit`

Wait for the answer. Don't ask anything else. The rest runs without stopping.

## 2. Work out the name

The file name is `<toolName>-<versionName>-<commit>.apk`:

- **toolName**: the `id` in `tool/lighttool.toml`, text after the last `.`
  (`io.github.elwindewitte.transit` → `transit`).
- **versionName**: `versionName` in `tool/lighttool.toml` (e.g. `0.2.0`).
- **commit**: `git rev-parse --short HEAD`. If `git status --porcelain` shows any changes,
  add `-dirty` (e.g. `a1b2c3d-dirty`), so a WIP build is never taken for that exact commit.

Also read `serverPackage`. It should be `com.lightos` (phone build). If it isn't, still build,
but warn me in the summary that this APK won't talk to LightOS on a real phone.

## 3. Build

Run from the repo root:

```bash
./gradlew :tool:assembleDebug
```

This is always a phone build: no `-DlightSdk.allowAltServerPackage` flag.

If it fails because Java can't be found, or with *"Cannot find a Java installation … matching
{languageVersion=17}"*, retry once with JDK 17:

```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home ./gradlew :tool:assembleDebug
```

If it still fails, stop and show me the relevant error lines in plain language. Don't edit any
code or config to make it build.

## 4. Copy and rename

Source: `tool/build/outputs/apk/debug/tool-debug.apk`.

Destination folder:
- `.context/apk`: `$(git rev-parse --show-toplevel)/.context/apk`, created with `mkdir -p`.
- `~/Downloads`: `$HOME/Downloads`.

Copy (don't move) the APK there under the new name. If a file with that name is already there,
overwrite it and tell me you did.

## 5. Report

Tell me, briefly:
- the full path of the APK, and its size;
- that it's a **debug** build for the **phone** (`serverPackage = com.lightos`);
- if the name has `-dirty`: that it includes uncommitted changes;
- any `serverPackage` warning from step 2;
- whether auto-build is on for this session.

## Auto-build after each commit

If I answered `Yes, after every commit`, auto-build is on for the rest of this session (this
conversation in this worktree). From then on:

- Every time **you** create a commit, run steps 2–5 straight after it without asking, into the
  folder I picked. The tree is usually clean right after a commit, so the name normally has no
  `-dirty`. Keep the report to one line: the path, or the error if the build failed.
- A failed auto-build doesn't undo or block the commit. Report it and carry on.
- It only follows commits you make. Commits I make myself in a terminal aren't seen. Running
  `/create-apk` again builds right away with the same folder.
- If I say "stop building APKs" (or similar), or run `/create-apk off`, turn it off and confirm.
  It also ends when the session ends. A new session asks again.
