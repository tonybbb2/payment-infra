package payment_infra.waitingroom;

import java.time.Instant;
import java.util.UUID;

/** An immutable snapshot; replace the stored ticket when its state changes. */
public record QueueTicket(
        UUID id,
        QueueTicketStatus status,
        Instant joinedAt,
        Instant admittedAt,
        Instant admissionExpiresAt
) {
    // admittedAt and admissionExpiresAt are null while WAITING.
    // The ticket ID is a lookup identifier, not yet an authorization token.
}
