# Local API walkthrough

Use a running [local stack](../../README.md), Bash, curl 7.55 or later, jq and OpenSSL. Run the sections in the same shell, with tracing off. They create a disposable account, remove only the sample material they created and leave the account in the local database. There is no account deletion endpoint. Repeated runs count toward the [registration limit](../security.md#request-limits).

## Start a session

Use a private temporary directory for credentials, cookies and header files. Read the CSRF value from the bootstrap response. Store the access token as a header file to keep it out of command arguments.

```bash
set -euo pipefail
umask 077
api=http://127.0.0.1:8080/api/v1
work=$(mktemp -d)
trap 'rm -f "$work/cookies" "$work/csrf" "$work/access" "$work/credentials.json"; rmdir "$work"' EXIT
jar="$work/cookies"
touch "$jar"
request() { curl --fail --silent --show-error -b "$jar" -c "$jar" "$@"; }

request "$api/auth/csrf" | jq -er '.headerName + ": " + .token' > "$work/csrf"
email="demo-$(openssl rand -hex 8)@example.test"
openssl rand -hex 24 | jq -Rn --arg email "$email" '{email:$email,password:input}' > "$work/credentials.json"

credentials() {
  request -H "@$work/csrf" -H 'Content-Type: application/json' \
    --data-binary "@$work/credentials.json" "$api/auth/$1"
}
credentials register | jq '{id,email}'
credentials login | jq -er '"Authorization: Bearer " + .accessToken' > "$work/access"
authorized() { request -H "@$work/access" "$@"; }
authorized "$api/users/me" | jq '{id,email}'
```

## Create, search and edit

Capture server-issued IDs and versions. The update below changes the question and removes the source link.

```bash
write_json() {
  authorized -X "$1" -H 'Content-Type: application/json' --data-binary @- "$api/$2"
}
subject=$(echo '{"name":"Biology"}' | write_json POST subjects | jq -er .id)
note=$(echo '{"title":"Cell","content":{"type":"doc","content":[{"type":"paragraph","content":[{"type":"text","text":"Mitochondria"}]}]}}' \
  | write_json POST "subjects/$subject/notes" | jq -er .id)
card=$(jq -n --arg id "$note" '{question:"Organelle?",answer:"Mitochondria",sourceNoteIds:[$id]}' \
  | write_json POST "subjects/$subject/flashcards")
card_id=$(jq -er .id <<< "$card")
authorized -G --data-urlencode 'query=mito' "$api/notes" | jq '.items[].title'
jq '{question:"Which organelles produce most cellular ATP?",answer,sourceNoteIds:[],version}' <<< "$card" \
  | write_json PUT "flashcards/$card_id" | jq '{id,version,sourceNoteIds}'
```

## Rotate, remove the sample material and sign out

The cookie jar must be updated after refresh. A second request with the old cookie can revoke the session. HTTP 204 responses have no JSON body.

```bash
request -X POST -H "@$work/csrf" "$api/auth/refresh" \
  | jq -er '"Authorization: Bearer " + .accessToken' > "$work/access"
authorized -X DELETE "$api/flashcards/$card_id"
authorized -X DELETE "$api/notes/$note"
authorized -X DELETE "$api/subjects/$subject"
authorized -X POST -H "@$work/csrf" "$api/auth/logout"
```

Exit the shell to remove the temporary files. For an existing account, use a private credentials file and skip registration. See the [API error table](README.md#errors) for failed requests.

## Browser integration

Use the local OpenAPI document at /v3/api-docs. Configure the exact browser origin in CORS_ALLOWED_ORIGINS. Keep the same scheme and host for both services during development, for example localhost with ports 3000 and 8080. Different ports require CORS. Mixing localhost with 127.0.0.1 can prevent SameSite=Strict cookie delivery. Use HTTPS with secure cookies outside local testing.

1. [Bootstrap CSRF and log in](authentication.md) using credentials mode include. Keep bearer tokens in memory. Serialize refresh and preserve cookies. Clear local account state on logout.
2. Load subjects, notes, decks and cards using returned IDs, versions and page metadata. Send complete editable fields on PUT. On 409 reload before resolving the edit. A 404 can also mean missing access.
3. Read the [algorithm catalogue and deck settings](learning.md). The settings version, planning version, plan digest and progress version have distinct meanings. Save settings using the advertised implementation and parameters.
4. For manual study PUT a new session UUID with settingsVersion under the deck's learning/sessions path. For planned study read [planning/plan](planning.md#http-contract), then PUT its revision to planning/sessions/{sessionId}. Reuse the same UUID after a lost response. If the preview is stale, reload before opening a different session.
5. Resume both flows through GET learning/sessions/{sessionId}. Render the question first. Respect nextEligibleAt when waiting. Optionally start timing the current attempt. Submit its rating with one UUID Idempotency-Key. Retry with identical URL, key, rating and activeMillis. Both 201 and 200 identify an accepted attempt. Fetch the next offer and refresh statistics.
6. Use planning/settings for pause and resume. Pause preserves manual study. Display inclusive goal dates as calendar dates in the saved zone. Treat timestamps as instants. Budgets use seconds and plan costs use milliseconds. Show missing measurements separately from zero and conditional estimates separately from observed facts.

Read application/problem+json on errors. Honor Retry-After on 429. Avoid blind retries on conflicts, expired credentials and ambiguous refresh failures. See the [API error table](README.md#errors).
