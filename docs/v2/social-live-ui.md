# S04 — Live social UI (#103)

The authenticated workspace now opens `SocialPane` through `SocialClient`; the existing FXML preview remains a gallery. The four directories are friends, incoming requests, people search and the actor's owned blocks. Mutations use the existing S01–S03 API and server-derived actor. Only FRIEND rows display online/offline; strangers and pending users have no presence label.

Search is debounced, pagination uses server cursors, and each response must match the current query/page revision. FRIENDS.CHANGED and PRESENCE.CHANGED invalidate the current page and cursor. Leaving the view, logging out, account invalidation and application shutdown close the pane subscriptions and clear its rows.

PresencePublisher consumes bounded first/last socket signals off the registry lock. It derives audience and online state from the same server directory service, with DB auth-version checks; pending users, strangers and blocked pairs receive no presence event. These are refresh hints, not a durable event stream; explicit refresh remains authoritative after overload or DB failure. Confirmation dialogs are asynchronous and close with the view.

`UserWorkspace.connectSocial(client, openChat)` accepts a typed `Consumer<SocialClient.Person>` for C07. The current application supplies no chat callback while its chat screen is still the V1 preview, so the live social pane does not offer a fake Chat success action. Minh's C07 must provide navigation using `person.userId()` and a real conversation response. Group creation remains Khoa/C07 integration work.

Verification is separate from release acceptance: `CompletionCheck` exercises the adapter over real TLS/PG16; `CompletionUiCheck` drives JavaFX search and a real pending invitation. The latter uses a deterministic provider for its composer scenario and does not certify external service access. See `anh-completion-status.md` for the latest recorded results.
