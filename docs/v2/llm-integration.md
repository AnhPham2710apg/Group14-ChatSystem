# L01–L03 — LLM adapter, authorization and composer (#129–#131)

## Protocol additions

- `LLM.CONTEXT {conversationId}` returns up to ten visible plaintext message excerpts, at most 600 characters each, for user review. Each item has messageId, senderId and text.
- `LLM.REWRITE {conversationId,draft,style,contextMessageIds:[],consent:true}` returns rewrittenText. Draft is limited to 2,000 characters. Style is NEUTRAL, FRIENDLY or FORMAL.
- `LLM.SUGGEST` uses the same payload and returns suggestions. The selected message ID list is unique, positive and limited to ten; every ID must still be visible to the actor in this conversation.

The existing envelope and error codes are unchanged. Common protocol DTOs were not expanded; these are domain adapters. These contract additions need affected-owner review before integration.

## Authorization and external work

The actor and auth version come from the socket, not JSON. The service checks an active account, eligible current participation and plaintext mode. E2EE is rejected for context, rewrite and suggestion. Context obeys the existing visible_messages predicate, including hidden/cleared history.

DB work takes locks in the established order: actor user, group (when present), conversation and actor participant. A concurrent group mode or membership transaction that owns the group lock must commit before the AI request reads authorization. Locks end before the provider call. The service checks permission and selected visibility again before returning the result.

Authorization is evaluated at those transaction boundaries. A change committed after the first read cannot recall content already sent to the provider; a failed post-call check suppresses the result. This is not a claim of instantaneous revocation of an external request.

The service admits up to four provider calls concurrently and one request per actor per ten seconds. Gemini REST uses an API-key header, HTTPS outside loopback tests, no redirects, bounded response bytes and request timeout. Errors never expose the key or provider body to clients. Endpoint/model/key are selected by deployment configuration; placeholder settings are not proof of access.

External configuration: CHAT_LLM_KEY, CHAT_LLM_MODEL and optional CHAT_LLM_ENDPOINT override the existing properties. Model availability must be verified by a synthetic live request before acceptance; no model has been certified in this session.

## Composer integration

The composer previews the exact excerpts and draft before asking consent. It never sends a chat message. Users can cancel, inspect and explicitly apply a result. Changing draft/conversation/session invalidates old callbacks. The current authenticated V1 chat preview cannot supply a live ID, so AI stays disabled there.

C07 must call `UserWorkspace.setLiveConversation(conversationId, encrypted)` using its real conversation selection, and update/reset it when mode or membership changes. Navigation away also resets the attachment. The server remains authoritative if the UI mode is stale. Social's live chat navigation callback must be installed by the same integration.

## Verification boundaries

CompletionCheck uses real PG16/TLS plus local mail/provider doubles. Its HTTP tests cover success, 401, 429, 503, oversized/malformed responses and a delayed response timeout. Group race tests use PostgreSQL lock queues, not assumed sleep ordering. CompletionUiCheck exercises consent and stale draft protection with a deterministic provider. The test result/evidence ledger is in anh-completion-status.md; live Gemini and final C07/E04 integration remain separate acceptance steps.

Implementation references: [Gemini generateContent](https://aistudio.google.com/api-reference/generate-content), [Jakarta SMTP properties](https://jakarta.ee/specifications/mail/1.6/apidocs/com/sun/mail/smtp/package-summary.html).
