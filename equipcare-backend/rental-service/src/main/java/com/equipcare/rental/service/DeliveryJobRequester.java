package com.equipcare.rental.service;

import com.equipcare.rental.dto.LogisticsJobRequest;
import com.equipcare.rental.entity.CatalogItem;
import com.equipcare.rental.entity.Rental;
import com.equipcare.rental.entity.ReturnRequest;
import com.equipcare.rental.enums.LogisticsJobPriority;
import com.equipcare.rental.enums.LogisticsJobType;
import com.equipcare.rental.repository.CatalogItemRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;

/**
 * Builds the logistics jobs of a rental and sends them to logistics-service:
 *   - RENTAL_DELIVERY: owning hospital -> renter's delivery address, the renter receives it (holds the OTP).
 *   - RETURN_PICKUP: pickup address -> owning hospital, the Hospital Manager receives it.
 * Called inside the caller's transaction: if logistics-service fails, the caller's change is rolled back.
 */
@Service
public class DeliveryJobRequester {

    private final LogisticsGateway logisticsGateway;
    private final OrgLookupService orgLookupService;
    private final CatalogItemRepository catalogItemRepository;
    private final Clock clock;
    private final LogisticsJobPriority deliveryPriority;

    public DeliveryJobRequester(LogisticsGateway logisticsGateway,
                                OrgLookupService orgLookupService,
                                CatalogItemRepository catalogItemRepository,
                                Clock clock,
                                @Value("${app.rental.delivery-priority}") LogisticsJobPriority deliveryPriority) {
        this.logisticsGateway = logisticsGateway;
        this.orgLookupService = orgLookupService;
        this.catalogItemRepository = catalogItemRepository;
        this.clock = clock;
        this.deliveryPriority = deliveryPriority;
    }

    /** Returns the new job id. Expected date = the rental's start date. */
    public String createDeliveryJob(Rental rental) {
        LogisticsJobRequest request = baseRequest(rental);
        request.setJobType(LogisticsJobType.RENTAL_DELIVERY);
        request.setPriority(deliveryPriority);
        request.setReceiverUserId(rental.getRenterId());
        request.setPickupAddress(orgLookupService.describeHospitalAddress(rental.getHospitalId()));
        request.setDropAddress(rental.getDeliveryAddress());
        request.setExpectedDate(rental.getStartDate());
        request.setNotes("Rental delivery for " + rental.getRentalId() + " (contract " + rental.getContractNo() + ")");
        return logisticsGateway.createJob(request);
    }

    /** Returns the new job id. Expected date = the preferred date, or today. */
    public String createReturnPickupJob(Rental rental, ReturnRequest returnRequest, LogisticsJobPriority priority) {
        LogisticsJobRequest request = baseRequest(rental);
        request.setJobType(LogisticsJobType.RETURN_PICKUP);
        request.setPriority(priority);
        request.setReturnId(returnRequest.getReturnId());
        request.setPickupAddress(returnRequest.getPickupAddress());
        request.setDropAddress(orgLookupService.describeHospitalAddress(rental.getHospitalId()));
        LocalDate expectedDate = returnRequest.getPreferredDate();
        if (expectedDate == null) {
            expectedDate = LocalDate.now(clock);
        }
        request.setExpectedDate(expectedDate);
        request.setNotes(returnRequest.getReturnType() + " " + returnRequest.getReturnId() + " of rental "
                + rental.getRentalId());
        return logisticsGateway.createJob(request);
    }

    private LogisticsJobRequest baseRequest(Rental rental) {
        LogisticsJobRequest request = new LogisticsJobRequest();
        request.setRentalId(rental.getRentalId());
        request.setRentalRequestId(rental.getRequestId());
        request.setCatalogItemId(rental.getCatalogItemId());
        request.setAssetId(rental.getAssetId());
        request.setEquipmentName(displayNameOf(rental.getCatalogItemId()));
        request.setHospitalId(rental.getHospitalId());
        request.setRenterId(rental.getRenterId());
        return request;
    }

    private String displayNameOf(String catalogItemId) {
        return catalogItemRepository.findById(catalogItemId)
                .map(CatalogItem::getDisplayName)
                .orElse(null);
    }
}
