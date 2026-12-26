---
name: design-loop
description: Use to take a screen or feature from design to reviewed code. Runs Figma design, Nielsen review, implementation, code review and security review as loops with exit rules.
---
# Design loop

The main session runs the loop and hands each stage to an agent. Agents do not start agents.
Reviewers change nothing; whoever built the work fixes it. Run one builder at a time per area.

Before any agent starts, write down what done means: acceptance criteria, edge cases and the
checks that must pass. Give each builder its own files and branch. Read docs/lessons.md and pass
the relevant lines on. Trust command output, exit codes and screenshots over an agent's report.

1. **Design.** Follow the `design-screen` skill and `docs/design-rules.md`: main, loading, empty,
   error and offline states in Figma, as editable layers.
2. **UX review loop.** Run the `ux-reviewer` agent on the Figma frames. It scores the 10 Nielsen
   heuristics, severity 0 to 4. Fix every 3 and 4 in Figma and review again with a new agent.
   Stop when none is left, or after 3 rounds.
3. **Ask the user to approve the design.** Show the screens and what remains. Do not write code
   before the answer.
4. **Code.** Follow `implement-task` on its own branch. Compare screenshots with the Figma frames.
5. **Gate.** Format, lint and tests pass on the combined commit. Read the output and the exit
   code. No review starts on a red gate.
6. **Verify in the real app.** Run it, walk each acceptance criterion and compare screenshots
   with the Figma frames. Say which steps nobody tried.
   Keep the walk as Maestro flows in `.maestro/` (`maestro test .maestro/<flow>.yaml`) and
   rerun them after each fix.
7. **Code review loop.** Run `code-reviewer` on the diff. Confirm each finding, fix the real ones
   with a test, review again. Stop when no high or medium finding is left, or after 3 rounds.
8. **Security review loop.** Run `security-reviewer` on the diff. Fix confirmed findings. A fix
   that changes code goes through steps 5 to 7 again. Stop when nothing high or medium is left,
   or after 2 rounds.
9. **Learn.** For each mistake that could happen again, add one line to docs/lessons.md, and
   where possible a test or a hook that makes it impossible.
10. **Report.** What was checked, what was fixed, what is left and what nobody verified.
11. **Pull request.** After the security findings are fixed, open a draft with the `open-pr`
    skill. Mark it ready only when CI is green and coverage on new code is at least 95%.

When a round limit is reached, stop and show the open findings to the user. Do not lower a
severity to get out of a loop.
