package ai.brahim.smartdesk.ticket.controller;

import ai.brahim.smartdesk.security.domain.SecurityUser;
import ai.brahim.smartdesk.ticket.domain.TicketPriority;
import ai.brahim.smartdesk.ticket.domain.TicketStatus;
import ai.brahim.smartdesk.ticket.service.TicketService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.time.OffsetDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/tickets")
@Validated
public class TicketController {
    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @PostMapping
    @PreAuthorize("hasRole('EMPLOYEE')")
    ResponseEntity<TicketService.TicketView> create(@AuthenticationPrincipal SecurityUser actor,
                                                     @Valid @RequestBody CreateTicketRequest request) {
        TicketService.TicketView ticket = ticketService.create(actor, request.title(), request.description());
        return ResponseEntity.created(URI.create("/api/tickets/" + ticket.ticketId())).body(ticket);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'TECHNICIAN', 'ADMIN')")
    Page<TicketService.TicketView> search(@AuthenticationPrincipal SecurityUser actor,
                                          @RequestParam(required = false) TicketStatus status,
                                          @RequestParam(required = false) TicketPriority priority,
                                          @RequestParam(required = false) @Positive Long categoryId,
                                          @RequestParam(required = false) OffsetDateTime createdAfter,
                                          @RequestParam(required = false) OffsetDateTime createdBefore,
                                          @RequestParam(required = false) @Size(max = 200) String title,
                                          @RequestParam(defaultValue = "0") @jakarta.validation.constraints.Min(0) int page,
                                          @RequestParam(defaultValue = "20") @jakarta.validation.constraints.Min(1)
                                          @jakarta.validation.constraints.Max(100) int size) {
        TicketService.TicketSearch filter = new TicketService.TicketSearch(status, priority, categoryId,
                createdAfter, createdBefore, title);
        return ticketService.search(actor, filter, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
    }

    @GetMapping("/{ticketId}")
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'TECHNICIAN', 'ADMIN')")
    TicketService.TicketView get(@AuthenticationPrincipal SecurityUser actor, @PathVariable @Positive Long ticketId) {
        return ticketService.findById(actor, ticketId);
    }

    @GetMapping("/{ticketId}/comments")
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'TECHNICIAN', 'ADMIN')")
    List<TicketService.CommentView> comments(@AuthenticationPrincipal SecurityUser actor,
                                             @PathVariable @Positive Long ticketId) {
        return ticketService.listComments(actor, ticketId);
    }

    @PostMapping("/{ticketId}/comments")
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'TECHNICIAN', 'ADMIN')")
    ResponseEntity<TicketService.CommentView> addComment(@AuthenticationPrincipal SecurityUser actor,
                                                          @PathVariable @Positive Long ticketId,
                                                          @Valid @RequestBody CommentRequest request) {
        return ResponseEntity.status(201).body(ticketService.addComment(actor, ticketId, request.content()));
    }

    @GetMapping("/{ticketId}/history")
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'TECHNICIAN', 'ADMIN')")
    List<TicketService.HistoryView> history(@AuthenticationPrincipal SecurityUser actor,
                                            @PathVariable @Positive Long ticketId) {
        return ticketService.history(actor, ticketId);
    }

    @PutMapping("/{ticketId}/classification")
    @PreAuthorize("hasRole('ADMIN')")
    ResponseEntity<Void> classify(@AuthenticationPrincipal SecurityUser actor,
                                  @PathVariable @Positive Long ticketId,
                                  @Valid @RequestBody ClassificationRequest request) {
        ticketService.classify(actor, ticketId, request.categoryId(), request.priority());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{ticketId}/assign")
    @PreAuthorize("hasRole('ADMIN')")
    ResponseEntity<Void> assign(@AuthenticationPrincipal SecurityUser actor,
                                @PathVariable @Positive Long ticketId,
                                @Valid @RequestBody AssignmentRequest request) {
        ticketService.assign(actor, ticketId, request.technicianId(), request.categoryId(), request.priority());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{ticketId}/reassign")
    @PreAuthorize("hasRole('ADMIN')")
    ResponseEntity<Void> reassign(@AuthenticationPrincipal SecurityUser actor,
                                  @PathVariable @Positive Long ticketId,
                                  @Valid @RequestBody ReassignmentRequest request) {
        ticketService.reassign(actor, ticketId, request.technicianId(), request.reason());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{ticketId}/start")
    @PreAuthorize("hasRole('TECHNICIAN')")
    ResponseEntity<Void> start(@AuthenticationPrincipal SecurityUser actor, @PathVariable @Positive Long ticketId) {
        ticketService.start(actor, ticketId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{ticketId}/resolve")
    @PreAuthorize("hasRole('TECHNICIAN')")
    ResponseEntity<Void> resolve(@AuthenticationPrincipal SecurityUser actor,
                                 @PathVariable @Positive Long ticketId,
                                 @Valid @RequestBody ResolutionRequest request) {
        ticketService.resolve(actor, ticketId, request.solution());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{ticketId}/resolution/accept")
    @PreAuthorize("hasRole('EMPLOYEE')")
    ResponseEntity<Void> acceptResolution(@AuthenticationPrincipal SecurityUser actor,
                                          @PathVariable @Positive Long ticketId) {
        ticketService.acceptResolution(actor, ticketId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{ticketId}/resolution/reject")
    @PreAuthorize("hasRole('EMPLOYEE')")
    ResponseEntity<Void> rejectResolution(@AuthenticationPrincipal SecurityUser actor,
                                          @PathVariable @Positive Long ticketId,
                                          @Valid @RequestBody RejectionRequest request) {
        ticketService.rejectResolution(actor, ticketId, request.reason());
        return ResponseEntity.noContent().build();
    }

    public record CreateTicketRequest(@NotBlank @Size(max = 200) String title, @NotBlank String description) { }
    public record CommentRequest(@NotBlank String content) { }
    public record ClassificationRequest(@NotNull @Positive Long categoryId, @NotNull TicketPriority priority) { }
    public record AssignmentRequest(@NotNull @Positive Long technicianId, @NotNull @Positive Long categoryId,
                                   @NotNull TicketPriority priority) { }
    public record ReassignmentRequest(@NotNull @Positive Long technicianId,
                                     @NotBlank @Size(max = 1000) String reason) { }
    public record ResolutionRequest(@NotBlank String solution) { }
    public record RejectionRequest(@NotBlank @Size(max = 1000) String reason) { }
}
