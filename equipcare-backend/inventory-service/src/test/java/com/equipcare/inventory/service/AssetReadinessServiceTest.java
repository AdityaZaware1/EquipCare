package com.equipcare.inventory.service;

import com.equipcare.inventory.entity.EquipmentAsset;
import com.equipcare.inventory.enums.CalibrationStatus;
import com.equipcare.inventory.enums.InspectionStatus;
import com.equipcare.inventory.enums.MaintenanceStatus;
import com.equipcare.inventory.enums.OperationalStatus;
import com.equipcare.inventory.enums.SanitizationStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests (no Spring, no database) for THE readiness rule: AssetReadinessService.recomputeOperationalStatus.
 * Each test starts from a fully "OK" asset and breaks one or more checks.
 */
class AssetReadinessServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 19);

    private AssetReadinessService readinessService;

    @BeforeEach
    void createService() {
        Clock fixedClock = Clock.fixed(TODAY.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneId.of("UTC"));
        readinessService = new AssetReadinessService(new AssetReadinessRules(fixedClock));
    }

    @Test
    void allChecksOkGivesAvailable() {
        EquipmentAsset asset = healthyAsset(OperationalStatus.MAINTENANCE);
        assertThat(readinessService.recomputeOperationalStatus(asset)).isEqualTo(OperationalStatus.AVAILABLE);
        assertThat(asset.getOperationalStatus()).isEqualTo(OperationalStatus.AVAILABLE);
    }

    @Test
    void failedInspectionWinsOverEverything() {
        EquipmentAsset asset = healthyAsset(OperationalStatus.AVAILABLE);
        asset.setInspectionStatus(InspectionStatus.FAILED);
        asset.setMaintenanceStatus(MaintenanceStatus.REQUIRED);
        asset.setCalibrationStatus(CalibrationStatus.EXPIRED);
        asset.setSanitizationStatus(SanitizationStatus.PENDING_SANITIZATION);
        assertThat(readinessService.recomputeOperationalStatus(asset)).isEqualTo(OperationalStatus.QUARANTINED);
    }

    @Test
    void pendingInspectionComesBeforeMaintenance() {
        EquipmentAsset asset = healthyAsset(OperationalStatus.AVAILABLE);
        asset.setInspectionStatus(InspectionStatus.PENDING);
        asset.setMaintenanceStatus(MaintenanceStatus.REQUIRED);
        assertThat(readinessService.recomputeOperationalStatus(asset)).isEqualTo(OperationalStatus.INSPECTION_PENDING);
    }

    @Test
    void pendingInspectionIgnoredWhenNotRequired() {
        EquipmentAsset asset = healthyAsset(OperationalStatus.AVAILABLE);
        asset.setInspectionRequired(false);
        asset.setInspectionStatus(InspectionStatus.PENDING);
        assertThat(readinessService.recomputeOperationalStatus(asset)).isEqualTo(OperationalStatus.AVAILABLE);
    }

    @Test
    void maintenanceNotClearedComesBeforeCalibration() {
        EquipmentAsset asset = healthyAsset(OperationalStatus.AVAILABLE);
        asset.setMaintenanceStatus(MaintenanceStatus.REQUIRED);
        asset.setCalibrationStatus(CalibrationStatus.EXPIRED);
        assertThat(readinessService.recomputeOperationalStatus(asset)).isEqualTo(OperationalStatus.MAINTENANCE);
    }

    @Test
    void calibrationDatePastGivesCalibrationDue() {
        EquipmentAsset asset = healthyAsset(OperationalStatus.AVAILABLE);
        asset.setNextCalibrationDate(TODAY.minusDays(1));
        assertThat(readinessService.recomputeOperationalStatus(asset)).isEqualTo(OperationalStatus.CALIBRATION_DUE);
    }

    @Test
    void calibrationComesBeforeSanitization() {
        EquipmentAsset asset = healthyAsset(OperationalStatus.AVAILABLE);
        asset.setCalibrationStatus(CalibrationStatus.EXPIRED);
        asset.setSanitizationStatus(SanitizationStatus.PENDING_SANITIZATION);
        assertThat(readinessService.recomputeOperationalStatus(asset)).isEqualTo(OperationalStatus.CALIBRATION_DUE);
    }

    @Test
    void notCleanGivesSanitizationPending() {
        EquipmentAsset asset = healthyAsset(OperationalStatus.AVAILABLE);
        asset.setSanitizationStatus(SanitizationStatus.PENDING_SANITIZATION);
        assertThat(readinessService.recomputeOperationalStatus(asset)).isEqualTo(OperationalStatus.SANITIZATION_PENDING);
    }

    @Test
    void busyStatusesAreNeverChanged() {
        for (OperationalStatus busyStatus : new OperationalStatus[]{OperationalStatus.IN_USE,
                OperationalStatus.RESERVED, OperationalStatus.IN_TRANSIT, OperationalStatus.RENTED,
                OperationalStatus.RETIRED, OperationalStatus.LOST}) {
            EquipmentAsset asset = healthyAsset(busyStatus);
            asset.setInspectionStatus(InspectionStatus.FAILED);
            assertThat(readinessService.recomputeOperationalStatus(asset)).isEqualTo(busyStatus);
        }
    }

    /** An asset where every check is OK, with the given starting status. */
    private EquipmentAsset healthyAsset(OperationalStatus startStatus) {
        EquipmentAsset asset = new EquipmentAsset();
        asset.setAssetId("EQ-TST-000001");
        asset.setOperationalStatus(startStatus);
        asset.setMaintenanceRequired(true);
        asset.setCalibrationRequired(true);
        asset.setInspectionRequired(true);
        asset.setMaintenanceStatus(MaintenanceStatus.CLEARED);
        asset.setCalibrationStatus(CalibrationStatus.VALID);
        asset.setNextCalibrationDate(TODAY.plusDays(90));
        asset.setInspectionStatus(InspectionStatus.PASSED);
        asset.setSanitizationStatus(SanitizationStatus.CERTIFIED_CLEAN);
        return asset;
    }
}
