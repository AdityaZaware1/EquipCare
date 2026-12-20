package com.equipcare.logistics.service;

import com.equipcare.common.scheduler.JobResult;
import com.equipcare.common.scheduler.ScheduledJob;
import com.equipcare.logistics.entity.Delivery;
import com.equipcare.logistics.enums.DeliveryStage;
import com.equipcare.logistics.enums.SchedulerJobName;
import com.equipcare.logistics.enums.SupportSource;
import com.equipcare.logistics.repository.DeliveryRepository;
import com.equipcare.logistics.repository.SupportTicketRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Phase 7 job OVERDUE_DELIVERY_CHECK (hourly): every delivery that is not DELIVERED and whose expected arrival
 * is more than app.logistics.overdue-alert-hours ago gets ONE support ticket from the system
 * (DELAY, HIGH), and the Logistics team is notified.
 *
 * Safe to run twice: a delivery that already has a SYSTEM ticket is skipped.
 */
@Component
public class OverdueDeliveryCheckJob implements ScheduledJob {

    private final DeliveryRepository deliveryRepository;
    private final SupportTicketRepository ticketRepository;
    private final SupportTicketCreator ticketCreator;
    private final Clock clock;
    private final int overdueAlertHours;
    private final String cron;
    private final boolean enabled;

    public OverdueDeliveryCheckJob(DeliveryRepository deliveryRepository,
                                   SupportTicketRepository ticketRepository,
                                   SupportTicketCreator ticketCreator,
                                   Clock clock,
                                   @Value("${app.logistics.overdue-alert-hours}") int overdueAlertHours,
                                   @Value("${app.scheduler.overdue-delivery-check.cron}") String cron,
                                   @Value("${app.scheduler.overdue-delivery-check.enabled}") boolean enabled) {
        this.deliveryRepository = deliveryRepository;
        this.ticketRepository = ticketRepository;
        this.ticketCreator = ticketCreator;
        this.clock = clock;
        this.overdueAlertHours = overdueAlertHours;
        this.cron = cron;
        this.enabled = enabled;
    }

    @Override
    public String getJobName() {
        return SchedulerJobName.OVERDUE_DELIVERY_CHECK.name();
    }

    @Override
    public String getJobLabel() {
        return SchedulerJobName.OVERDUE_DELIVERY_CHECK.getLabel();
    }

    @Override
    public String getCron() {
        return cron;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }

    @Override
    public JobResult execute() {
        LocalDateTime cutoff = LocalDateTime.now(clock).minusHours(overdueAlertHours);
        List<Delivery> overdueDeliveries = deliveryRepository
                .findByStageNotAndExpectedArrivalAtBeforeOrderByExpectedArrivalAtAsc(DeliveryStage.DELIVERED, cutoff);

        int ticketsCreated = 0;
        for (Delivery delivery : overdueDeliveries) {
            if (ticketRepository.existsByDeliveryIdAndSource(delivery.getDeliveryId(), SupportSource.SYSTEM)) {
                continue;
            }
            ticketCreator.createOverdueDeliveryTicket(delivery, overdueAlertHours);
            ticketsCreated++;
        }
        String summary = overdueDeliveries.size() + " overdue deliveries found, " + ticketsCreated
                + " new support tickets created";
        return new JobResult(overdueDeliveries.size(), ticketsCreated, summary);
    }
}
