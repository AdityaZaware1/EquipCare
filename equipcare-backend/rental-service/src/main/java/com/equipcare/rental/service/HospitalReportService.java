package com.equipcare.rental.service;

import com.equipcare.common.exception.BusinessException;
import com.equipcare.common.report.ReportMath;
import com.equipcare.rental.constants.RentalConstants;
import com.equipcare.rental.dto.CatalogReportRow;
import com.equipcare.rental.dto.CategoryDistributionRow;
import com.equipcare.rental.dto.HospitalReportResponse;
import com.equipcare.rental.dto.HospitalSummary;
import com.equipcare.rental.dto.MonthlyRevenueRow;
import com.equipcare.rental.dto.RentalAssetView;
import com.equipcare.rental.dto.StatusBreakdownRow;
import com.equipcare.rental.dto.TopEquipmentRow;
import com.equipcare.rental.entity.CatalogItem;
import com.equipcare.rental.entity.Rental;
import com.equipcare.rental.enums.CatalogStatus;
import com.equipcare.rental.enums.ExtensionStatus;
import com.equipcare.rental.enums.RentalCategory;
import com.equipcare.rental.enums.RentalRequestStatus;
import com.equipcare.rental.enums.RentalStatus;
import com.equipcare.rental.repository.CatalogItemRepository;
import com.equipcare.rental.repository.RecallRepository;
import com.equipcare.rental.repository.RentalExtensionRepository;
import com.equipcare.rental.repository.RentalRepository;
import com.equipcare.rental.repository.RentalRequestRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Phase 7: the Hospital Manager's Branch Reports page. Every number is computed here from the database;
 * React only draws it. Hospital Managers always get their own hospital; Inventory Manager / Group Admin
 * must name one (hospitalId).
 */
@Service
public class HospitalReportService {

    /** "Active" rentals, same rule as the dashboards: on the way to the renter or with the renter. */
    private static final List<RentalStatus> ACTIVE_RENTAL_STATUSES = List.of(RentalStatus.DISPATCHED, RentalStatus.ACTIVE);

    private final RentalRepository rentalRepository;
    private final RentalRequestRepository requestRepository;
    private final RentalExtensionRepository extensionRepository;
    private final RecallRepository recallRepository;
    private final CatalogItemRepository catalogItemRepository;
    private final OrgLookupService orgLookupService;
    private final InventoryGateway inventoryGateway;
    private final RentalAccessGuard accessGuard;
    private final Clock clock;
    private final int revenueMonths;
    private final int topEquipmentLimit;

    public HospitalReportService(RentalRepository rentalRepository,
                                 RentalRequestRepository requestRepository,
                                 RentalExtensionRepository extensionRepository,
                                 RecallRepository recallRepository,
                                 CatalogItemRepository catalogItemRepository,
                                 OrgLookupService orgLookupService,
                                 InventoryGateway inventoryGateway,
                                 RentalAccessGuard accessGuard,
                                 Clock clock,
                                 @Value("${app.report.revenue-months}") int revenueMonths,
                                 @Value("${app.report.top-equipment-limit}") int topEquipmentLimit) {
        this.rentalRepository = rentalRepository;
        this.requestRepository = requestRepository;
        this.extensionRepository = extensionRepository;
        this.recallRepository = recallRepository;
        this.catalogItemRepository = catalogItemRepository;
        this.orgLookupService = orgLookupService;
        this.inventoryGateway = inventoryGateway;
        this.accessGuard = accessGuard;
        this.clock = clock;
        this.revenueMonths = revenueMonths;
        this.topEquipmentLimit = topEquipmentLimit;
    }

    @Transactional(readOnly = true)
    public HospitalReportResponse getReport(String requestedHospitalId) {
        String hospitalId = resolveHospitalId(requestedHospitalId);
        List<Rental> rentals = rentalRepository.findByHospitalIdOrderByCreatedAtDescRentalIdDesc(hospitalId);
        List<CatalogItem> catalogItems = catalogItemRepository.findByHospitalIdOrderByCatalogItemIdAsc(hospitalId);
        BigDecimal earnedRevenue = sumRevenue(rentals, true);
        BigDecimal openRevenue = sumRevenue(rentals, false);

        return HospitalReportResponse.builder()
                .hospitalId(hospitalId)
                .hospitalName(hospitalNameOf(hospitalId))
                .rentalRevenue(earnedRevenue.add(openRevenue))
                .earnedRevenue(earnedRevenue)
                .openRevenue(openRevenue)
                .utilizationRate(ReportMath.percent(countNotAvailable(catalogItems), catalogItems.size()))
                .catalogAssets(catalogItems.size())
                .activeRentals(countRentals(rentals, ACTIVE_RENTAL_STATUSES))
                .completedRentals(countRentals(rentals, List.of(RentalStatus.RETURNED)))
                .approvedRequests(requestRepository.countByHospitalIdAndStatus(hospitalId, RentalRequestStatus.APPROVED)
                        + requestRepository.countByHospitalIdAndStatus(hospitalId, RentalRequestStatus.RECALLED))
                .rejectedRequests(requestRepository.countByHospitalIdAndStatus(hospitalId, RentalRequestStatus.REJECTED))
                .pendingRequests(requestRepository.countByHospitalIdAndStatus(hospitalId, RentalRequestStatus.PENDING))
                .extensionsApproved(extensionRepository.countByHospitalIdAndStatus(hospitalId, ExtensionStatus.APPROVED))
                .recalls(recallRepository.findByHospitalIdOrderByRecalledAtDescRecallIdDesc(hospitalId).size())
                .averageRentalDays(averageRentalDays(rentals))
                .statusBreakdown(buildStatusBreakdown(catalogItems))
                .categoryDistribution(buildCategoryDistribution(catalogItems))
                .monthlyRevenue(buildMonthlyRevenue(rentals))
                .topEquipment(buildTopEquipment(rentals, catalogItems))
                .build();
    }

    /** Rows for the "Export Catalog CSV" file. */
    @Transactional(readOnly = true)
    public List<CatalogReportRow> getCatalogRows(String requestedHospitalId) {
        String hospitalId = resolveHospitalId(requestedHospitalId);
        String hospitalName = hospitalNameOf(hospitalId);
        Map<String, RentalAssetView> assetsById = inventoryGateway.getRentalPoolByAssetIdOrNull();
        List<CatalogReportRow> rows = new ArrayList<>();
        for (CatalogItem item : catalogItemRepository.findByHospitalIdOrderByCatalogItemIdAsc(hospitalId)) {
            CatalogReportRow row = CatalogReportRow.builder()
                    .catalogItemId(item.getCatalogItemId())
                    .assetId(item.getAssetId())
                    .name(item.getDisplayName())
                    .category(item.getRentalCategory().name())
                    .statusLabel(ReportMath.enumLabel(item.getCatalogStatus().name()))
                    .location(hospitalName)
                    .dailyRate(item.getDailyRate())
                    .build();
            if (assetsById != null && assetsById.get(item.getAssetId()) != null) {
                row.setManufacturer(assetsById.get(item.getAssetId()).getManufacturer());
            }
            rows.add(row);
        }
        return rows;
    }

    /** Hospital Manager: always their own hospital (the parameter is ignored). Others: hospitalId required. */
    private String resolveHospitalId(String requestedHospitalId) {
        if (accessGuard.isHospitalManager()) {
            return accessGuard.getOwnHospitalId();
        }
        if (requestedHospitalId == null || requestedHospitalId.isBlank()) {
            throw new BusinessException(RentalConstants.HOSPITAL_ID_REQUIRED_MESSAGE);
        }
        return requestedHospitalId.trim();
    }

    private String hospitalNameOf(String hospitalId) {
        HospitalSummary hospital = orgLookupService.getHospitalsByIdOrEmpty().get(hospitalId);
        if (hospital == null) {
            return null;
        }
        return hospital.getHospitalName();
    }

    /** returned = true: only RETURNED rentals; false: every other rental. */
    private BigDecimal sumRevenue(List<Rental> rentals, boolean returned) {
        BigDecimal total = BigDecimal.ZERO;
        for (Rental rental : rentals) {
            boolean isReturned = rental.getStatus() == RentalStatus.RETURNED;
            if (isReturned == returned && rental.getTotalCost() != null) {
                total = total.add(rental.getTotalCost());
            }
        }
        return total;
    }

    private long countNotAvailable(List<CatalogItem> catalogItems) {
        long count = 0;
        for (CatalogItem item : catalogItems) {
            if (item.getCatalogStatus() != CatalogStatus.AVAILABLE) {
                count++;
            }
        }
        return count;
    }

    private long countRentals(List<Rental> rentals, List<RentalStatus> statuses) {
        long count = 0;
        for (Rental rental : rentals) {
            if (statuses.contains(rental.getStatus())) {
                count++;
            }
        }
        return count;
    }

    private Double averageRentalDays(List<Rental> rentals) {
        if (rentals.isEmpty()) {
            return null;
        }
        long totalDays = 0;
        for (Rental rental : rentals) {
            totalDays += ChronoUnit.DAYS.between(rental.getStartDate(), rental.getEndDate()) + 1;
        }
        return ReportMath.roundToOneDecimal((double) totalDays / rentals.size());
    }

    /** Every catalog status in order (also statuses with 0 items): where the branch's rental devices are right now. */
    private List<StatusBreakdownRow> buildStatusBreakdown(List<CatalogItem> catalogItems) {
        List<StatusBreakdownRow> rows = new ArrayList<>();
        for (CatalogStatus status : CatalogStatus.values()) {
            long count = 0;
            for (CatalogItem item : catalogItems) {
                if (item.getCatalogStatus() == status) {
                    count++;
                }
            }
            rows.add(new StatusBreakdownRow(status, ReportMath.enumLabel(status.name()), count,
                    ReportMath.percent(count, catalogItems.size())));
        }
        return rows;
    }

    /** Only the categories that have catalog items. */
    private List<CategoryDistributionRow> buildCategoryDistribution(List<CatalogItem> catalogItems) {
        List<CategoryDistributionRow> rows = new ArrayList<>();
        for (RentalCategory category : RentalCategory.values()) {
            long count = 0;
            for (CatalogItem item : catalogItems) {
                if (item.getRentalCategory() == category) {
                    count++;
                }
            }
            if (count > 0) {
                rows.add(new CategoryDistributionRow(category, count, ReportMath.percent(count, catalogItems.size())));
            }
        }
        return rows;
    }

    /** The last N months by rental start date (oldest first), also months without rentals. */
    private List<MonthlyRevenueRow> buildMonthlyRevenue(List<Rental> rentals) {
        List<MonthlyRevenueRow> rows = new ArrayList<>();
        for (YearMonth month : ReportMath.lastMonths(YearMonth.now(clock), revenueMonths)) {
            BigDecimal revenue = BigDecimal.ZERO;
            long rentalCount = 0;
            for (Rental rental : rentals) {
                if (YearMonth.from(rental.getStartDate()).equals(month)) {
                    revenue = revenue.add(rental.getTotalCost());
                    rentalCount++;
                }
            }
            rows.add(new MonthlyRevenueRow(month.toString(), ReportMath.monthLabel(month), revenue, rentalCount));
        }
        return rows;
    }

    /** Revenue and number of rentals per catalog item, highest revenue first, at most topEquipmentLimit rows. */
    private List<TopEquipmentRow> buildTopEquipment(List<Rental> rentals, List<CatalogItem> catalogItems) {
        Map<String, TopEquipmentRow> rowsByItemId = new LinkedHashMap<>();
        for (Rental rental : rentals) {
            TopEquipmentRow row = rowsByItemId.get(rental.getCatalogItemId());
            if (row == null) {
                row = new TopEquipmentRow(rental.getCatalogItemId(), displayNameOf(rental.getCatalogItemId(), catalogItems),
                        0, BigDecimal.ZERO);
                rowsByItemId.put(rental.getCatalogItemId(), row);
            }
            row.setRentals(row.getRentals() + 1);
            row.setRevenue(row.getRevenue().add(rental.getTotalCost()));
        }
        List<TopEquipmentRow> rows = new ArrayList<>(rowsByItemId.values());
        rows.sort(Comparator.comparing(TopEquipmentRow::getRevenue).reversed());
        if (rows.size() > topEquipmentLimit) {
            return new ArrayList<>(rows.subList(0, topEquipmentLimit));
        }
        return rows;
    }

    private String displayNameOf(String catalogItemId, List<CatalogItem> catalogItems) {
        for (CatalogItem item : catalogItems) {
            if (item.getCatalogItemId().equals(catalogItemId)) {
                return item.getDisplayName();
            }
        }
        return catalogItemId;
    }
}
