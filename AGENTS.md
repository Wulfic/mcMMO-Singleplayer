# Agent Instructions (master)

`master` is **documentation only**: README, `BANDS.md`, `wiki/` and this file. There is no code, build, test or
workflow here, and nothing on `master` is edited by hand.

- **Work happens on the current band, `mc/26.x`.** Check it out and read its `AGENTS.md` (the binding rules) and
  `TODO.md` (the work) before doing anything.
- **`master` is written only by the band's `scripts/master-docs.py`.** It computes `master`'s whole tree from the
  band (README, wiki, LICENSE, and the band's `master-docs/` folder for the files only `master` carries), dry run by
  default, `--force` to write. To change anything here, change it on the band and run the script.
- 🔴 **Never merge `master` into a band, or a band into `master`.** `master` is an ancestor of every band, so a merge
  of `master` into a band applies the commit that removed the code from `master`: the band's code is deleted.
- **Never force-push `master`.** A wrong `master` is fixed forward with the script.

See `BANDS.md` for every band, its Minecraft versions, loaders and status.
