package payment_infra.waitingroom;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/waiting-room/tickets")
@Profile("dev")
public class WaitingRoomController {
    private final WaitingRoomService service;

    // Connects the development-only ticket API to the exercise service.
    public WaitingRoomController(WaitingRoomService service) { this.service = service; }

    // Reuses a join key on refresh so the same logical join does not create another queue entry.
    @PostMapping
    public QueueTicket join(@Valid @RequestBody JoinRequest request) {
        return service.join(request.joinKey());
    }

    // Allows polling without advancing the queue; admission will be controlled separately.
    @GetMapping("/{ticketId}")
    public QueueTicket get(@PathVariable UUID ticketId) { return service.get(ticketId); }

    public record JoinRequest(@NotBlank @Size(max = 255) String joinKey) {}
}
