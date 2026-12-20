package com.equipcare.logistics.service;

import com.equipcare.common.exception.BusinessException;
import com.equipcare.common.exception.ForbiddenException;
import com.equipcare.common.exception.ResourceNotFoundException;
import com.equipcare.logistics.constants.LogisticsConstants;
import com.equipcare.logistics.dto.DeliveryResponse;
import com.equipcare.logistics.entity.Delivery;
import com.equipcare.logistics.entity.LogisticsJob;
import com.equipcare.logistics.enums.DeliveryStage;
import com.equipcare.logistics.repository.DeliveryRepository;
import com.equipcare.logistics.repository.LogisticsJobRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Reading deliveries: the logistics lists, one delivery, and both legs of one rental. */
@Service
public class DeliveryQueryService {

    private final DeliveryRepository deliveryRepository;
    private final LogisticsJobRepository jobRepository;
    private final JobService jobService;
    private final LogisticsAccessGuard accessGuard;
    private final DeliveryResponseAssembler responseAssembler;

    public DeliveryQueryService(DeliveryRepository deliveryRepository,
                                LogisticsJobRepository jobRepository,
                                JobService jobService,
                                LogisticsAccessGuard accessGuard,
                                DeliveryResponseAssembler responseAssembler) {
        this.deliveryRepository = deliveryRepository;
        this.jobRepository = jobRepository;
        this.jobService = jobService;
        this.accessGuard = accessGuard;
        this.responseAssembler = responseAssembler;
    }

    /** filter: "active" (not delivered yet), "completed" (delivered), or empty = all. Newest first. */
    @Transactional(readOnly = true)
    public List<DeliveryResponse> listDeliveries(String filter) {
        boolean onlyActive = LogisticsConstants.DELIVERY_FILTER_ACTIVE.equalsIgnoreCase(trimmed(filter));
        boolean onlyCompleted = LogisticsConstants.DELIVERY_FILTER_COMPLETED.equalsIgnoreCase(trimmed(filter));
        if (!trimmed(filter).isEmpty() && !onlyActive && !onlyCompleted) {
            throw new BusinessException("status must be 'active' or 'completed'");
        }

        List<Delivery> matchingDeliveries = new ArrayList<>();
        for (Delivery delivery : deliveryRepository.findAllByOrderByDispatchedAtDescDeliveryIdDesc()) {
            boolean delivered = delivery.getStage() == DeliveryStage.DELIVERED;
            if (onlyActive && delivered) {
                continue;
            }
            if (onlyCompleted && !delivered) {
                continue;
            }
            matchingDeliveries.add(delivery);
        }
        return responseAssembler.toDeliveryResponses(matchingDeliveries);
    }

    /** Logistics / admin, or the receiver of this delivery. */
    @Transactional(readOnly = true)
    public DeliveryResponse getDelivery(String deliveryId) {
        Delivery delivery = deliveryRepository.findById(deliveryId)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery", deliveryId));
        LogisticsJob job = jobService.findJob(delivery.getJobId());
        accessGuard.checkCanSeeDelivery(job);
        return responseAssembler.toDeliveryResponse(delivery);
    }

    /** Both legs (delivery + return pickup) of one rental, oldest first. Jobs without a driver are skipped. */
    @Transactional(readOnly = true)
    public List<DeliveryResponse> listByRental(String rentalId) {
        List<LogisticsJob> jobs = jobRepository.findByRentalIdOrderByCreatedAtAscJobIdAsc(rentalId);
        List<Delivery> deliveries = new ArrayList<>();
        for (LogisticsJob job : jobs) {
            if (!accessGuard.canFollowRental(job)) {
                throw new ForbiddenException(LogisticsConstants.NOT_OWN_DELIVERY_MESSAGE);
            }
            Optional<Delivery> delivery = deliveryRepository.findByJobId(job.getJobId());
            delivery.ifPresent(deliveries::add);
        }
        return responseAssembler.toDeliveryResponses(deliveries);
    }

    private String trimmed(String value) {
        if (value == null) {
            return "";
        }
        return value.trim();
    }
}
