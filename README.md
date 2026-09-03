# PlainCraft Wings Dimension Recovery

Fixes a Wings: AC client/server state split after dimension transfers.

- Explicit Wings takeoff requests can recover from a transferred vanilla-flight flag.
- Rejected server requests immediately synchronize authoritative `is_flying=false` to the client.
- Wing type changes are synchronized to tracking clients instead of remaining in the previous model and flight cache.
- The local player also reconciles the cached apparatus with the actually equipped wing item.
- Pressing the Wings takeoff key releases a still-running TwilightTeleport input lock.
- A repeated server takeoff request re-arms the Wings flight state instead of leaving stale throttle and stall state active.
- Equipment changes are synchronized authoritatively to the owning client and nearby observers.
- Every local grounded takeoff receives the lift pulse on the client that owns movement.
- The first takeoff after a dimension transfer receives a client/server aerodynamic recovery impulse when needed, including during a fast fall.
- Logs acceptance/rejection state for the next in-game verification.
