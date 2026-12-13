# Orison design goals

No change can break these goals. Only the maintainer can change a design goal. An edge goes from a goal to a goal that it serves.

```mermaid
flowchart BT
  J[A reader can judge a decision before changing it]
  J1[A reader can find the current decision behind something: its reason and the options that it rejected] --> J
  J2[A reader knows the source of each reason] --> J
  R[A reader takes the right meaning from what they read]
  R1[A reader needs no context that only the writer had] --> R
  R2[Each word and sentence has one reading] --> R
  R3[An agent that follows a skill does not misjudge a result] --> R
  R1 --> J
  R2 --> J
  E[A reader spends as little reading as the other goals allow]
  E1[A reader reads only what the task needs] --> E
```

## Mod goals

- Orisons extend Slay the Spire's cards and rewards without requiring changes to the base game beyond the mod JAR and its dependencies.
- A player can understand the effects of their Orisons from the game UI.
- The use of Morimens assets stays within the [permissions in the README](../../README.md#授權與版權聲明-license--copyright-notice).
