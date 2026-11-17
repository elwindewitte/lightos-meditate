---
description: Review the branch with /code-review, explain the findings in plain words, let me pick what to fix, then open the PR
---

Open a pull request for the current branch, but **always review it first**. I want to
understand what the review found before anything goes up, so explain it like I'm five
and keep it short. Follow these steps in order.

1. **Check where we are.** Run `git status` and `git branch --show-current`.
   - If the branch name is empty (detached HEAD), STOP. Tell me to check out a branch first.
   - If I'm on `main`, STOP. Tell me to make a branch first; open nothing.
   - If there are uncommitted changes, list them in one short line each.
     - Changes to files git already tracks: commit them with a clear message so the
       review sees everything.
     - **Untracked files: don't add them on your own.** Stage files by name, never
       `git add -A` / `git add .`. If any untracked file looks like it belongs to the change,
       ask me in this message whether to include it, then stop and wait. Never include
       anything that looks like a secret or local junk (`.env`, keystores, `*.jks`,
       `local.properties`, logs, scratch files). Mention that you left those out.
   - Run `git fetch origin` and `git diff --stat origin/main...HEAD`. If there's no
     difference, tell me there's nothing to open a PR for and stop.

2. **Review the changes.** Invoke the `code-review` skill with the explicit target
   `origin/main...HEAD`. Don't rely on its default scope: once the branch is pushed, the
   default compares against the branch's own remote copy and can review nothing.
   - Level: don't pass one if I've typed one before (it reuses my last one). If I never
     have, pass `medium`. Never pick `max` or `ultra` yourself.
   - Don't pass `--comment` or `--fix`. Nothing gets posted or changed yet. You read the
     results yourself, and the next step is how I get them.

3. **Explain the findings — ELI5, short.** Write a numbered list, most serious first.
   For each finding, at most two short lines:
   - **What's wrong**, in plain everyday words (no jargon, no code).
   - **What could happen** if we leave it.
   Add the `file:line` at the end as a reference only. If there are no findings, say
   "The review found nothing to fix." and skip to step 4 with fewer options.

4. **Ask me what to do — as plain text in this message, then stop.**
   **Do NOT use the AskUserQuestion tool (or any popup/prompt tool) here.** A popup
   covers the findings, and I need to read them while I choose. Write the options as a
   numbered list right under the findings, then end your turn and wait for my reply.
   - Put your **recommended option first** and mark it `(recommended)`.
   - Keep each option to one line. Typical set (adapt to the findings):
     ```
     What should I do?
     1. Fix #1 and #2, then open the PR (recommended)
     2. Fix everything, then open the PR
     3. Open the PR as-is
     4. Stop — don't open a PR
     ```
   - With no findings, offer just "Open the PR (recommended)" and "Stop".
   - I may answer with a number or in my own words ("fix 1 and 3") — both are fine.

5. **Do what I picked.**
   - Apply the chosen fixes.
   - Run `./gradlew :tool:check` if the branch or the fixes touch anything the build reads:
     Kotlin, `*.gradle.kts`, `gradle.properties`, `tool/lighttool.toml`, or anything under
     `tool/`, `sdk/` or `plugin/`. Skip it only for docs-only changes. If it can't find
     Java 17, see the JDK note under "Build & sideload" in CLAUDE.md.
   - **If check fails:** tell me plainly what broke. Then put the worktree back the way it was
     before your fixes (`git restore` on the files you changed; your earlier commits stay),
     so a broken half-fix is never left lying around, and stop.
   - Commit the fixes with a clear message, then `git push -u origin HEAD`.

6. **Open the PR.** Follow the "`gh pr create` picking the wrong base repo" rule in
   CLAUDE.md (under "Known post-sync gotchas"). In short: take `<owner>/<repo>` from
   `git remote get-url origin`, **not** from `gh repo view`, which can wrongly answer with
   `lightphone/light-sdk`. Then run
   `gh pr create --repo <owner>/<repo> --base main --head <branch>`.
   - Title: short, what the change does.
   - Body: a few bullets on what changed, then "Review": which findings were fixed and
     which were left, each with a one-line reason.
   - If a PR for this branch already exists, push and tell me its URL instead.
   - **Say how to merge it: always "Create a merge commit"**, never "Squash and merge".
     Squashing throws away the SDK/template history that `/sync-sdk` and `/sync-template` rely
     on, and the next sync then conflicts (see "Merge commits only" and "Squash-merged sync PRs"
     in CLAUDE.md). Conductor's Merge button squashes, so tell me to merge on GitHub instead.
     Put this as a one-line "How to merge" at the end of the PR body, too.
   - **Check the repo enforces it.** Run
     `gh api repos/<owner>/<repo> --jq '{allow_merge_commit, allow_squash_merge, allow_rebase_merge}'`.
     If squash or rebase is still allowed, say so in one line and offer the command that turns
     them off (see "Merge commits only" in CLAUDE.md). It changes a GitHub setting, so don't run
     it without my yes.
   - Finish with one short message: the PR URL, one line on what was fixed or left, and
     the merge button to use ("Create a merge commit", on GitHub).
