# Codex demo report — 2027-01-01

## Done
- Step 1: merged `round50b` into `main` after the four laptop server suites passed, then branched `codex/demo-mod-compat`; changes are pushed to GitHub and Gitea.
- Quark 4.1-482 with Oddities is marked Works well. The crate GUI, hopper-fed copper pipe transfer, inventory assertions and screenshots were reviewed; the Trowel placed a mixed-mod hotbar block.
- Create's powered gears, brackets, Super Glue joined bearing contraption and pulley checks passed; screenshots were reviewed. The Tinkers-to-Create fluid transfer did not pass. A final fixture run exited -1 after Tinkers smeltery structure ticking failed while its multiblock was destabilized by the test layout.
- TaCZ 1.2.0 client launch failed in the bundled simplebedrockmodel particle renderer. MODS.md now records Launches with issues; gameplay remains untested.
- Latest laptop task exited; `laptop.ps1 -Status` reported no known running work.

## Not done
- Create is still Launches with issues. TaCZ, MalisisDoors/MalisisCore, Morph and E4MC did not reach Works well. Fisk's Superheroes and the remaining MODS entries were not started.
- Step 3 was not started: no popup, release publication or Prism instance update. No claim that all requested mods work.

## Next
- Fix the Tinkers/Create test setup so it leaves the smeltery multiblock intact and reaches a hot, populated state; rerun the fluid assertion before changing Create's status.
- Continue the remaining mod list in HANDOFF-demo.md order. Start no laptop work until checking the board and laptop status.
- At the 18:00 local cutoff, this report reflects the unfinished work and the known blockers.
