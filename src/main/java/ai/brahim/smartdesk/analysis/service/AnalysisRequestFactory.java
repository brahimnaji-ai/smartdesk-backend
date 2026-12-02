package ai.brahim.smartdesk.analysis.service;

import ai.brahim.smartdesk.analysis.domain.TicketAnalysisRequest;
import ai.brahim.smartdesk.category.domain.CategoryEntity;
import ai.brahim.smartdesk.category.repository.CategoryRepository;
import ai.brahim.smartdesk.ticket.domain.TicketEntity;
import ai.brahim.smartdesk.ticket.repository.TicketRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AnalysisRequestFactory {
    private final TicketRepository ticketRepository;
    private final CategoryRepository categoryRepository;

    public AnalysisRequestFactory(TicketRepository ticketRepository, CategoryRepository categoryRepository) {
        this.ticketRepository = ticketRepository;
        this.categoryRepository = categoryRepository;
    }

    @Transactional(readOnly = true)
    public TicketAnalysisRequest forTicket(long ticketId) {
        TicketEntity ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new IllegalStateException("Analysis ticket no longer exists"));
        var categoryCodes = categoryRepository.findByActiveOrderByCodeAsc("Y").stream()
                .map(CategoryEntity::getCode)
                .toList();
        return TicketAnalysisRequest.builder()
                .title(ticket.getTitle())
                .description(ticket.getDescription())
                .activeCategoryCodes(categoryCodes)
                .build();
    }
}
