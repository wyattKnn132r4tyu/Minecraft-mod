# StudyDesk

A school assistant that keeps track of what you have due and tells you what to
work on. One HTML file — open it in a browser, no install, no account, no server.

**[`index.html`](index.html)** — download it, double-click it, done. Everything
saves to that browser's local storage, so nothing you type leaves your device.

## What it does

**Type assignments in plain English.** The quick-add box at the top reads what
you write and fills in the details:

| You type | It understands |
| --- | --- |
| `Lab report for Chem due friday 2h !!` | Chemistry · due Friday · 2 hours · high priority |
| `Read chapter 4 for History tomorrow 45m` | History · due tomorrow · 45 min · reading |
| `Essay draft #English due in 3 days` | English · due in 3 days · essay |
| `Problem set due 12/24` | due Dec 24 |

It picks up dates (`today`, `tomorrow`, weekday names, `in 3 days`, `next week`,
`12/24`), how long something will take (`2h`, `90m`), priority (`!!`, `urgent`,
`whenever`), the class (by name, or with `#tag`), and the kind of work — essay,
exam, lab, reading, project, presentation. A preview under the box shows what it
worked out before you hit Enter, so nothing gets silently mangled. If you skip
the estimate, it guesses from the type: essays 90 min, exams 2 hours, and so on.

**Today** puts the overdue pile, what's due today and tomorrow, and the rest of
the week on one screen, with a "Start here" list of the three things that
actually matter most right now.

**Assistant** answers questions about your own work, in a chat box:

- *What should I work on?* — the top three, and why the first one won
- *What's due this week?* — with the total hours
- *Am I behind?* — the overdue list, oldest first
- *How much work do I have left?* — total hours, and roughly how much per day to clear the week
- *What's due for Chemistry?* — anything class-specific
- *Plan my next 2 hours* — a real timetable with start times, capped work blocks and breaks, most urgent first

**Assignments** is the full list with open/done and per-class filters.
**Classes** holds names, teachers and rooms, and gives each class a colour that
shows up everywhere else.

## How it decides what's urgent

Each open assignment gets a score. Anything overdue jumps to the top and climbs
the longer it sits there. Otherwise urgency ramps up over the last eight days
before the due date. Priority adds to it, and longer tasks get a small nudge so
you start the big things before the quick ones.

The planner takes that order and packs it into the time you give it, capping any
single session at 50 minutes and dropping in a 10-minute break before you'd pass
an hour of straight work. Long assignments get a first session rather than
swallowing the whole evening.

## Keeping your data

It lives in your browser's local storage, which means it's tied to that browser
on that device — it won't follow you to your phone, and clearing site data wipes
it. **Export backup** at the bottom writes a JSON file; **Import backup** reads
one back. That's also how you move it to another computer.

**Load sample data** fills it with a fake week if you want to look around before
committing anything real.

## Small things

- `/` from anywhere jumps to the quick-add box
- Light and dark, following your system, or forced either way with the Theme button
- **Note** on any row for extra detail; **Delete** removes it
- Works offline — there's no network code in it at all
