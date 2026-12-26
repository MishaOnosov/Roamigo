# Design rules

## Figma file
One page per flow, one page "Components", one page "Archive". Name screens by flow and number.
Colours, type, radius and spacing are variables with light and dark modes. No raw hex values
on screens. Build from components and auto layout, so text and size changes reflow.
Every screen has its loading, empty, error, offline and no permission state.
Sample data looks real but names no real person.

## Layout
Phone frame 390 x 844, also checked at 320 x 480, landscape and 200% text.
Touch targets at least 48. Text contrast at least 4.5:1. Colour is never the only signal.
One primary action per screen. It stays reachable without hunting.

## Motion
Motion explains where something came from or what changed. 200 to 400 ms, ease out.
Everything still works with "remove animations" turned on.

## Nielsen's 10 heuristics
Check every screen against these and write down what fails.

1. Visibility of system status. Loading, saving, syncing and offline are shown.
2. Match the real world. The user's words, dates and units, not internal terms.
3. User control and freedom. Back, cancel and undo. No dead ends.
4. Consistency and standards. Same thing, same name and look. Follow the platform.
5. Error prevention. Disable what cannot work, confirm what cannot be undone.
6. Recognition over recall. Show options and recent choices.
7. Flexibility and efficiency. Shortcuts and good defaults for frequent tasks.
8. Aesthetic and minimal design. Remove what does not help the current task.
9. Help users recover from errors. Say what happened and what to do, with a retry.
10. Help and documentation. Short hints where needed, never required to use the app.

## Before handing over to code
Flow is clickable as a prototype. States are drawn. Heuristics checked. Each screen lists the
data it needs, and anything the app does not have is marked as new work.
