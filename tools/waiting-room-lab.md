# Waiting room: implementation skeleton

This is an unfinished learning exercise. Valid calls to its service currently return HTTP 501, and its HTTP endpoints exist only with the `dev` profile. No scheduler admits customers yet. Reservation endpoints are unchanged and do not enforce queue admission.

## Scenario

Many customers arrive together. We want to let a controlled number attempt checkout while the rest wait. The waiting room manages admission; the existing PostgreSQL reservation transaction still decides who can acquire inventory.

Begin with a single global FIFO queue in one application instance. FIFO means the order in which joins are registered under the service lock, not a guarantee about when people clicked in their browsers.

## Files and responsibilities

- `QueueTicketStatus.java`: WAITING, ADMITTED, COMPLETED, EXPIRED.
- `QueueTicket.java`: immutable ticket snapshot with an admission deadline.
- `WaitingRoomService.java`: storage and TODOs for join, lookup, admission, completion, and expiry.
- `WaitingRoomController.java`: development-only join/status routes. They delegate to the unfinished service.

The storage has three parts:

```text
waitingOrder:     ticket IDs in FIFO order
tickets:          ticket ID -> current ticket snapshot
ticketByJoinKey:  repeated join key -> original ticket ID
```

The methods are synchronized so operations spanning all three collections share one lock. Without that, two concurrent joins could both miss the key lookup and create duplicate tickets. This lock coordinates only threads in one JVM.

## Implement in small steps

### 1. Join and lookup

Implement only `join()` and `get()` first.

- Repeated joins using the same key return the same ticket without changing its position.
- Different keys create different tickets.
- Once 1,000 customers are waiting, new joins receive 429; existing tickets can still be retrieved.
- A missing ticket returns 404.

The key identifies a logical join, not an authenticated customer. Multiple keys per person and bot protection are later problems.

### 2. Manual admission

Implement `admitNext(batchLimit, now)` and test it directly before adding scheduling.

- Admit the oldest waiting tickets.
- Keep at most 20 tickets in ADMITTED state.
- Expire overdue admissions before counting occupied slots.
- Return the tickets admitted by this call.

Calling `admitNext(5, now)` limits one batch to five. It does not mean five per second. A later scheduler could trigger batches at fixed intervals. Admission rate and active admission count are different controls.

### 3. Completion and expiration

Implement `complete()` and `expireAdmissions()` using the explicit `now` argument, so tests can advance time without sleeping.

- Completion changes ADMITTED to COMPLETED only while its deadline remains valid.
- Completion retries must not free another slot.
- At the deadline, an admission is EXPIRED, even if a cleanup job has not run yet.
- Expiring a waiting-room ticket does not cancel an inventory reservation or terminate an in-flight request.

An admission cap bounds active tickets. It is not automatically a hard cap on backend operations: a slow operation could outlive its admission. We will discuss that distinction before integration.

### 4. Connect admission to reservations later

Before claiming that the queue protects checkout, design server-side admission verification, token ownership, deadline checks, reuse prevention, and retry behavior. The ticket ID alone is not an implemented authorization token.

Consider what happens if a token is consumed but the reservation fails, or a reservation commits and its HTTP response is lost. Do not simply reject every retry because a token was already used.

Only after those rules are clear should the reservation API require admission. This skeleton deliberately leaves that integration unfinished.

## Manual requests after implementing join/get

Start the backend with the dev profile. In another terminal:

```powershell
$baseUrl = 'http://localhost:8081'
$request = @{ joinKey = [guid]::NewGuid().ToString() } | ConvertTo-Json
$first = Invoke-RestMethod -Method Post -Uri "$baseUrl/waiting-room/tickets" -ContentType 'application/json' -Body $request
$retry = Invoke-RestMethod -Method Post -Uri "$baseUrl/waiting-room/tickets" -ContentType 'application/json' -Body $request
$first.id -eq $retry.id
Invoke-RestMethod -Uri "$baseUrl/waiting-room/tickets/$($first.id)"
```

Expected once implemented: the ID comparison is True and the ticket stays WAITING until an admission operation runs. Before implementation, expect 501.

## Tests to write as each step becomes functional

1. Concurrent joins sharing a key create one ticket.
2. Distinct joins preserve registration order and reject overflow without changing the queue.
3. Admission respects both batch size and available slots.
4. Completion and expiry free each slot once; an admission at its exact deadline cannot complete.
5. Restarting the service loses all in-memory state: observe why two instances cannot share this queue.

The waiting limit does not bound historical ticket/key maps. Before a longer-running experiment, define retention, cleanup, and what an old join-key retry should mean. Redis is a later option for shared state, once these behaviors are understood.

First question: why must checking `ticketByJoinKey` and inserting into all three collections happen under the same lock?
