package payment_infra.waitingroom;

import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.UUID;

/** Learning skeleton: all operations intentionally fail until their TODOs are implemented. */
@Service
@Profile("dev")
public class WaitingRoomService {
    private final Queue<UUID> waitingOrder = new ArrayDeque<>();
    private final Map<UUID, QueueTicket> tickets = new HashMap<>();
    private final Map<String, UUID> ticketByJoinKey = new HashMap<>();

    // Initial experiment values, not measured backend capacity.
    private static final int MAX_WAITING = 1000;
    private static final int MAX_ACTIVE_ADMISSIONS = 20;
    private static final Duration ADMISSION_TTL = Duration.ofMinutes(2);

    // Registers a FIFO ticket or returns the ticket already associated with this join key.
    public synchronized QueueTicket join(String joinKey) {
        // TODO 1: Validate a nonblank key of at most 255 characters (also for non-HTTP callers).
        // TODO 2: If ticketByJoinKey contains the key, return its existing ticket, even if the queue is full.
        // TODO 3: Reject a new join when waitingOrder.size() reaches MAX_WAITING (HTTP 429).
        // TODO 4: Create a WAITING ticket, update both maps, then append its ID to waitingOrder.
        // These steps must share one lock: thread-safe collections alone would not make them atomic.
        throw unfinished("join");
    }

    // Reads a ticket without changing its position or admitting the customer.
    public synchronized QueueTicket get(UUID ticketId) {
        // TODO: Return tickets.get(ticketId), or HTTP 404 if it is absent.
        throw unfinished("get");
    }

    // Admits the oldest waiting tickets up to both the batch limit and available admission slots.
    public synchronized List<QueueTicket> admitNext(int batchLimit, Instant now) {
        // TODO 1: Validate batchLimit > 0 and a non-null time.
        // TODO 2: Expire elapsed admissions before counting active ADMITTED tickets.
        // TODO 3: Compute free slots = MAX_ACTIVE_ADMISSIONS - active admissions.
        // TODO 4: Poll at most min(batchLimit, free slots) IDs from waitingOrder in FIFO order.
        // TODO 5: Replace each ticket with ADMITTED, preserving id/joinedAt and setting its deadline.
        // TODO 6: Return only the newly admitted tickets. Do not reserve or charge anything here.
        // A batch limit is not a per-second rate limit; that also requires a timed admission policy.
        throw unfinished("admitNext");
    }

    // Ends an admission once; eventually a trusted checkout workflow will call this method.
    public synchronized QueueTicket complete(UUID ticketId, Instant now) {
        // TODO: Look up the ticket and enforce its deadline before changing its state.
        // ADMITTED -> COMPLETED; repeated COMPLETED calls return the existing snapshot.
        // WAITING or EXPIRED cannot complete (HTTP 409). Do not expose this as an untrusted bypass.
        throw unfinished("complete");
    }

    // Expires elapsed ADMITTED tickets so abandoned admissions stop occupying queue slots.
    public synchronized int expireAdmissions(Instant now) {
        // TODO: Replace ADMITTED tickets whose deadline <= now with EXPIRED and return the count.
        // Repeat calls must not expire/count the same ticket twice. This does not release inventory.
        throw unfinished("expireAdmissions");
    }

    // Makes unfinished behavior explicit instead of pretending a ticket has been admitted.
    private ResponseStatusException unfinished(String operation) {
        return new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED,
                "Waiting-room exercise not implemented: " + operation);
    }
}
