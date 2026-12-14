# Moving PrimmGram into its own GitHub repository

Status: **plan only. Nothing has been pushed anywhere.** Each push in this guide
waits for two things: the new repository exists, and write access to it has been
checked.

## 1. What exists today

| Item | Where | State |
|---|---|---|
| `index.html .rtf` (NFT BOBRS page) | `NFT-BOBRS/nft-bobrs`, commit `36f8144` ("Add files via upload") | Untouched. It is never modified or deleted by any step below. |
| PrimmGram commits | local branch `claude/wizardly-hawking-hhu445` in this cloud container | Never pushed: the 403 on the NFT repository blocked it. |
| Safety copy | local branch `backup/primmgram-phase2-2026-12-14` (points at `290d7aa`) | Unchanged |

The first seven PrimmGram commits, oldest first. They all sit on top of `36f8144`:

```
f641c37 Import Telegram for Android 13.4.6 (7421) as the PrimmGram upstream base
b028159 Build: PrimmGram package id, credentials and signing from secrets
6c20fa7 Use PrimmGram's own Android account type and contact MIME types
eaca38d Branding: PrimmGram name and original launcher icon
bb9c236 CI: GitHub Actions workflow that builds the APK
8625f77 Docs: research report, build and credential guides, change log
290d7aa Devlog: record local compile and resource verification
```

Later phases add more commits to the same branch. Every procedure below moves
**every commit after `36f8144`**, however many there are by then.

Two facts that matter:

* None of the PrimmGram commits touches `index.html .rtf`. Checked with
  `git log 36f8144..HEAD -- 'index.html .rtf'`, which prints nothing.
* Git marks this clone as "shallow" because of how the upstream snapshot was
  fetched. The shallow commit (`4a0740d`) is **not** an ancestor of the branch,
  which was checked with `git merge-base --is-ancestor`. So the branch history is
  complete, and pushing it is not affected.

> **Biggest risk: the container is temporary.** Right now the commits exist only
> inside this cloud session's container, and a new Claude session would start
> without them. Move them out of this session: either push from this session once
> access works, or download the `git bundle` this session hands you, which is a
> complete offline copy of the branch.

## 2. Two ways to transfer

### Option A: push the branch unchanged

```
git remote add primmgram https://github.com/<owner>/<repo>.git
git push primmgram claude/wizardly-hawking-hhu445:main
```

* All commit SHAs stay exactly as they are. This is the simplest option and loses
  nothing.
* The PrimmGram repository then begins with the NFT commit `36f8144`, so
  `index.html .rtf` is part of PrimmGram's history and tree. If you want the
  repository to be only PrimmGram, that is clutter.

### Option B (recommended): a clean PrimmGram-only history, made in a separate copy

You end up with the same PrimmGram commits and the same contents, authors, dates
and messages. The only difference is that the NFT root commit is left out. Every
step runs in a **new, separate clone**. The working copy, both local branches and
the NFT repository are only read, never changed.

```
# 1. A separate clone of the branch. The original stays untouched.
git clone --no-local --single-branch --branch claude/wizardly-hawking-hhu445 \
    /home/user/nft-bobrs /tmp/primmgram-export
cd /tmp/primmgram-export

# 2. Leave the NFT file out of this copy only (pip install git-filter-repo).
#    In this copy, the commit that added only that file becomes empty and is
#    pruned. Its original stays in the NFT repository and in the local branches.
git filter-repo --path 'index.html .rtf' --invert-paths --force

# 3. Check that no work was lost (see section 3).

# 4. Only after access has been checked (section 4):
git remote add primmgram https://github.com/<owner>/<repo>.git
git push primmgram HEAD:main
```

`index.html .rtf` stays in `NFT-BOBRS/nft-bobrs`, on its `main`, and on both
local branches. It is only absent from the new repository.

The new commits get new SHAs, because their root commit changes. git-filter-repo
records which old SHA became which new one in `.git/filter-repo/commit-map`.

**This was rehearsed in this session on 2026-12-14, in a scratch clone, with
nothing pushed.** Results:

| Check | Result |
|---|---|
| Commits after filtering | 7. `36f8144` was pruned and the others kept. |
| `git diff <original tip> <new tip>` | Only `index.html .rtf` removed. Every other file is byte-identical. |
| `git patch-id --stable` per commit | All 7 are identical to the originals (`f641c37→b4cdb93`, `b028159→d6fc640`, `6c20fa7→53ce55b`, `eaca38d→d857c81`, `bb9c236→f469976`, `8625f77→22adf40`, `290d7aa→8056908`). |
| Author, date, message of every commit | Identical |
| Submodule pointers (gitlinks) | All 28 kept |
| Export clone shallow? | No |
| Original repository afterwards | Same tip `290d7aa`, `index.html .rtf` still tracked, working tree clean |

The SHAs above are from the rehearsal at `290d7aa`. A rerun after later commits
gives new SHAs for those commits, while the existing ones map the same way.

## 3. Checks to run before pushing (Option B)

Run these inside the export clone:

```
git fetch /home/user/nft-bobrs claude/wizardly-hawking-hhu445:refs/verify/original
# expect exactly one line: index.html .rtf deleted
git diff --stat refs/verify/original HEAD
# expect the same number of commits
git rev-list --count 36f8144..refs/verify/original
git rev-list --count HEAD
# expect "SAME" for every commit
paste <(git log --reverse --format=%H refs/verify/original ^36f8144) \
      <(git log --reverse --format=%H HEAD) | while read o n; do
  [ "$(git show $o | git patch-id --stable | cut -d' ' -f1)" = \
    "$(git show $n | git patch-id --stable | cut -d' ' -f1)" ] && echo "SAME $o $n" || echo "DIFF $o $n"
done
```

After the push, `git ls-remote primmgram main` has to print the same SHA as
`git rev-parse HEAD`.

## 4. Getting the new repository ready, and the permissions push needs

1. **Create an empty repository** on GitHub, for example `<owner>/primmgram`. Do
   **not** add a README, licence or `.gitignore`, so it has no history of its own
   to reconcile.
   * **Public** is recommended. PrimmGram is GPL v2+, so its source has to be
     available to anyone who receives the APK anyway. Public repositories also get
     GitHub Actions minutes free on standard runners.
   * A private repository on GitHub Free has 2,000 Actions minutes a month. A full
     native build for four ABIs can use a large share of that.
2. **Give Claude access:**
   * Connect GitHub to your Claude account at https://claude.ai/connect-github.
   * Install the Claude GitHub App on the account or organisation that owns the
     new repository. Under "Only select repositories", add the new repository, or
     choose all repositories.
3. **Permissions the push needs.** The App asks for these when you install it;
   accept them for the new repository.

   | Permission | Why |
   |---|---|
   | Contents: **Read & write** | Push commits and branches |
   | Workflows: **Read & write** | GitHub refuses any push that adds or changes a file under `.github/workflows/`, such as our `build-apk.yml`, unless the pusher has this permission |
   | Metadata: Read | Always required; it lets the repository be seen at all |
   | Actions: Read | Read workflow runs and logs, so build results can be reported truthfully |
   | Pull requests: Read & write | Only if work should arrive as pull requests |

   * Your own GitHub account needs Write (or Admin) access to the repository. On
     the repository you create yourself, you have this automatically.
   * In an organisation, an organisation owner may have to approve the App
     installation.
   * If you later protect `main`, add a rule exception or push to a branch and
     merge through a pull request.
4. **Attach and check access, still without pushing.** Give me `<owner>/<repo>`.
   I attach it to this session with push access, then run:
   * `gh api repos/<owner>/<repo> --jq .permissions.push`, which must print `true`;
   * `git ls-remote https://github.com/<owner>/<repo>.git`, which must succeed and
     list nothing, because the repository is empty.

   Only when both pass, and you have confirmed which branch the code should go to
   (recommended: `main` of the new, empty repository), does the push happen.
5. **After the push:**
   * Re-create the Actions secrets in the new repository, under Settings → Secrets
     and variables → Actions. The names are listed in
     [API_CREDENTIALS.md](API_CREDENTIALS.md) and [BUILDING.md](BUILDING.md).
     Secrets are not copied between repositories.
   * Point the repository URLs at the new repository, in a **new commit**, not by
     rewriting anything: the default update URL in `gradle/primmgram.gradle` and
     the links in `README.md` and `docs/`.
   * Watch the first Actions run, and report its real result.

## 5. What is never done

* No `git reset`, no `--force` push, no rebase, and no rewriting of
  `claude/wizardly-hawking-hhu445`, `backup/primmgram-phase2-2026-12-14`, or
  anything in `NFT-BOBRS/nft-bobrs`.
* `index.html .rtf` is not deleted or edited anywhere it currently exists.
* Nothing is pushed before the repository exists and access has been checked.
