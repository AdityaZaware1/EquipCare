package com.equipcare.rental.service;

import com.equipcare.rental.dto.CatalogItemResponse;
import com.equipcare.rental.dto.HospitalRentalSummaryResponse;
import com.equipcare.rental.dto.RentalRequestResponse;
import com.equipcare.rental.dto.RenterSummaryResponse;
import com.equipcare.rental.entity.CatalogItem;
import com.equipcare.rental.entity.RentalRequest;
import com.equipcare.rental.enums.CatalogStatus;
import com.equipcare.rental.enums.ExtensionStatus;
import com.equipcare.rental.enums.RentalRequestStatus;
import com.equipcare.rental.enums.RentalStatus;
import com.equipcare.rental.enums.ReturnStatus;
import com.equipcare.rental.repository.CartItemRepository;
import com.equipcare.rental.repository.CatalogItemRepository;
import com.equipcare.rental.repository.RentalExtensionRepository;
import com.equipcare.rental.repository.RentalRepository;
import com.equipcare.rental.repository.RentalRequestRepository;
import com.equipcare.rental.repository.ReturnRequestRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/** The KPI numbers of the renter dashboard and the Hospital Manager's rental catalog page. */
@Service
public class RentalDashboardService {

    /** "Active" rentals on the dashboards: on the way to the renter or with the renter. */
    private static final List<RentalStatus> ACTIVE_RENTAL_STATUSES = List.of(RentalStatus.DISPATCHED, RentalStatus.ACTIVE);

    /** Returns that are not finished yet. */
    private static final List<ReturnStatus> OPEN_RETURN_STATUSES = List.of(
            ReturnStatus.RETURN_REQUESTED,
            ReturnStatus.PICKUP_IN_TRANSIT,
            ReturnStatus.DELIVERED_TO_HOSPITAL,
            ReturnStatus.PENDING_CHECKS
    );

    private final RentalRequestRepository requestRepository;
    private final RentalRepository rentalRepository;
    private final CartItemRepository cartItemRepository;
    private final CatalogItemRepository catalogItemRepository;
    private final RentalResponseAssembler rentalResponseAssembler;
    private final CatalogResponseAssembler catalogResponseAssembler;
    private final RentalAccessGuard accessGuard;
    private final RentalExtensionRepository extensionRepository;
    private final ReturnRequestRepository returnRepository;
    private final int recentRequestLimit;

    public RentalDashboardService(RentalRequestRepository requestRepository,
                                  RentalRepository rentalRepository,
                                  CartItemRepository cartItemRepository,
                                  CatalogItemRepository catalogItemRepository,
                                  RentalResponseAssembler rentalResponseAssembler,
                                  CatalogResponseAssembler catalogResponseAssembler,
                                  RentalAccessGuard accessGuard,
                                  RentalExtensionRepository extensionRepository,
                                  ReturnRequestRepository returnRepository,
                                  @Value("${app.rental.recent-request-limit}") int recentRequestLimit) {
        this.requestRepository = requestRepository;
        this.rentalRepository = rentalRepository;
        this.cartItemRepository = cartItemRepository;
        this.catalogItemRepository = catalogItemRepository;
        this.rentalResponseAssembler = rentalResponseAssembler;
        this.catalogResponseAssembler = catalogResponseAssembler;
        this.accessGuard = accessGuard;
        this.extensionRepository = extensionRepository;
        this.returnRepository = returnRepository;
        this.recentRequestLimit = recentRequestLimit;
    }

    @Transactional(readOnly = true)
    public RenterSummaryResponse getRenterSummary() {
        String renterId = accessGuard.currentUserId();
        List<RentalRequest> myRequests = requestRepository.findByRenterIdOrderByCreatedAtDescRequestIdDesc(renterId);
        List<RentalRequest> recentRequests = new ArrayList<>();
        for (RentalRequest request : myRequests) {
            if (recentRequests.size() >= recentRequestLimit) {
                break;
            }
            recentRequests.add(request);
        }
        List<RentalRequestResponse> recentResponses = rentalResponseAssembler.toRequestResponses(recentRequests);

        return RenterSummaryResponse.builder()
                .pendingRequests(requestRepository.countByRenterIdAndStatus(renterId, RentalRequestStatus.PENDING))
                .approvedRequests(requestRepository.countByRenterIdAndStatus(renterId, RentalRequestStatus.APPROVED))
                .activeRentals(rentalRepository.countByRenterIdAndStatusIn(renterId, ACTIVE_RENTAL_STATUSES))
                .cartCount(cartItemRepository.countByUserId(renterId))
                .returnsInProgress(returnRepository.countByRenterIdAndStatusIn(renterId, OPEN_RETURN_STATUSES))
                .pendingExtensions(extensionRepository.countByRenterIdAndStatus(renterId, ExtensionStatus.PENDING))
                .recentRequests(recentResponses)
                .build();
    }

    /** "bookableItems" needs inventory's readiness: one call for all items; 0 when inventory is down. */
    @Transactional(readOnly = true)
    public HospitalRentalSummaryResponse getHospitalSummary() {
        String hospitalId = accessGuard.getOwnHospitalId();
        List<CatalogItem> items = catalogItemRepository.findByHospitalIdOrderByCatalogItemIdAsc(hospitalId);
        long publishedItems = 0;
        long reservedItems = 0;
        for (CatalogItem item : items) {
            if (item.isPublished()) {
                publishedItems++;
            }
            if (item.getCatalogStatus() == CatalogStatus.RESERVED) {
                reservedItems++;
            }
        }
        long bookableItems = 0;
        for (CatalogItemResponse response : catalogResponseAssembler.toResponses(items)) {
            if (response.isBookable()) {
                bookableItems++;
            }
        }

        return HospitalRentalSummaryResponse.builder()
                .catalogItems(items.size())
                .publishedItems(publishedItems)
                .bookableItems(bookableItems)
                .reservedItems(reservedItems)
                .pendingRequests(requestRepository.countByHospitalIdAndStatus(hospitalId, RentalRequestStatus.PENDING))
                .awaitingDispatch(rentalRepository.countByHospitalIdAndStatus(hospitalId, RentalStatus.AWAITING_DISPATCH))
                .activeRentals(rentalRepository.countByHospitalIdAndStatusIn(hospitalId, ACTIVE_RENTAL_STATUSES))
                .pendingExtensions(extensionRepository.countByHospitalIdAndStatus(hospitalId, ExtensionStatus.PENDING))
                .returnsToConfirm(returnRepository.countByHospitalIdAndStatus(hospitalId, ReturnStatus.DELIVERED_TO_HOSPITAL))
                .returnsInChecks(returnRepository.countByHospitalIdAndStatus(hospitalId, ReturnStatus.PENDING_CHECKS))
                .build();
    }
}
