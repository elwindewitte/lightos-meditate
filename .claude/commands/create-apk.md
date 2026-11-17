---
description: Build the tool's APK (finished or work in progress) as [toolName]-[version]-[commit].apk in .context/apk or ~/Downloads, optionally after every commit in this session
---

Build an APK of this tool and give it a clear name. It may be a finished milestone or work in
progress. Either way it gets the same name format and the same steps.

## 0. Arguments

The argument passed to this command is: `$ARGUMENTS`

- If it's `off`: turn auto-build off for this session (see "Auto-build after each commit"),
  confirm it in one line, and stop. Don't ask anything and don't build.
- Anything else, or nothing: carry on with step 1.

## 1. Ask first, before anything else

If auto-build is already on in this session, skip the questions, reuse the folder I picked
then, and build right away. Otherwise, before reading files, running git or starting Gradle, ask
me with **one** `AskUserQuestion` call holding two questions:

1. "Where should the APK go?"
   - `.context/apk`: "In this worktree's .context/apk folder (kept out of git)"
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
- **commit**: `git rev-parse --short HEAD`. If `git status --porcelain --untracked-files=no`
  shows any changes to tracked files, add `-dirty-<YYYYMMDD-HHMM>` (local time, e.g.
  `a1b2c3d-dirty-20261117-0918`). A WIP build is then never taken for that exact commit, and two
  WIP builds at the same commit don't overwrite each other. Untracked files don't count.

Read values only from active lines, not comments: match `^id *=`, `^versionName *=` and
`^serverPackage *=` (the toml has a commented-out `# serverPackage = …` emulator line, so ignore
lines starting with `#`). `serverPackage` should be `com.lightos`, the phone build. If it isn't,
still build, but remember the actual value for the report.

## 3. Build

Run from the repo root:

```bash
./gradlew :tool:assembleDebug
```

Don't add the `-DlightSdk.allowAltServerPackage` flag.

If it fails because Java can't be found, or with *"Cannot find a Java installation … matching
{languageVersion=17}"*, retry once with JDK 17. Find it in this order and use the first that
exists:

1. `/usr/libexec/java_home -v 17` (finds any installed JDK 17 on macOS)
2. `/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home` (Homebrew, Apple Silicon)
3. `/usr/local/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home` (Homebrew, Intel)

```bash
JAVA_HOME="<that path>" ./gradlew :tool:assembleDebug
```

If none exists, tell me to run `brew install openjdk@17`. If the build still fails, stop and
explain the relevant error lines in plain language. Don't edit any code or config to make it build.

## 4. Copy and rename

Source: `tool/build/outputs/apk/debug/tool-debug.apk`.

Destination folder:
- `.context/apk`: `$(git rev-parse --show-toplevel)/.context/apk`, created with `mkdir -p`.
  After copying, check `git check-ignore -q <the new apk>`. If it isn't ignored, warn me that the
  APK could get committed, and suggest adding `.context/` to `.gitignore`. Don't change `.gitignore`
  yourself.
- `~/Downloads`: `$HOME/Downloads`.

Copy (don't move) the APK there under the new name. If a file with that name is already there
(a clean rebuild of the same commit), overwrite it and tell me you did.

## 5. Report

Tell me, briefly:
- the full path of the APK, and its size;
- that it's a **debug** build, and who it's for: the **phone** if `serverPackage = com.lightos`.
  Otherwise give the actual value and warn that this APK won't talk to LightOS on a real phone.
  Don't claim it's a phone build in that case;
- if the name has `-dirty`: that it includes uncommitted changes;
- any "not ignored by git" warning from step 4;
- whether auto-build is on for this session.

## Auto-build after each commit

If I answered `Yes, after every commit`, auto-build is on for the rest of this session (this
conversation in this worktree). From then on:

- Every time **you** create a normal commit, run steps 2–5 straight after it without asking,
  into the folder I picked. Keep the report to one line: the path, or the error if the build
  failed.
- **Skip it** for merge commits, and for any commit made while `/sync-sdk`, `/sync-template` or
  another multi-commit flow is running. Instead, build once when that flow has finished, and only
  if it finished successfully. Never build on a half-merged tree.
- A failed auto-build doesn't undo or block the commit. Report it and carry on.
- It only follows commits you make. Commits I make myself in a terminal aren't seen. Running
  `/create-apk` again builds right away with the same folder.
- If I say "stop building APKs" (or similar), or run `/create-apk off`, turn it off and confirm.
  It also ends when the session ends. A new session asks again.
