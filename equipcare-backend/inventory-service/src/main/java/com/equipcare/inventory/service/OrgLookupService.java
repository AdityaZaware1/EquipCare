package com.equipcare.inventory.service;

import com.equipcare.common.exception.BusinessException;
import com.equipcare.common.exception.ServiceUnavailableException;
import com.equipcare.inventory.client.OrgServiceClient;
import com.equipcare.inventory.constants.InventoryConstants;
import com.equipcare.inventory.dto.HospitalSummary;
import com.equipcare.inventory.dto.SettingsSummary;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Asks org-service (over OpenFeign) for things inventory-service does not store itself:
 * hospitals and the platform settings.
 */
@Service
public class OrgLookupService {

    private static final Logger LOGGER = LoggerFactory.getLogger(OrgLookupService.class);

    private final OrgServiceClient orgServiceClient;
    private final int fallbackCalibrationWarningDays;

    public OrgLookupService(OrgServiceClient orgServiceClient,
                            @Value("${app.calibration-warning-days}") int fallbackCalibrationWarningDays) {
        this.orgServiceClient = orgServiceClient;
        this.fallbackCalibrationWarningDays = fallbackCalibrationWarningDays;
    }

    /** The hospital must exist and be ACTIVE (needed before we put equipment there). */
    public void checkHospitalIsActive(String hospitalId) {
        getActiveHospital(hospitalId);
    }

    /** Loads the hospital from org-service; 400 if it does not exist or is not ACTIVE, 503 if org-service is down. */
    public HospitalSummary getActiveHospital(String hospitalId) {
        HospitalSummary hospital;
        try {
            hospital = orgServiceClient.getHospital(hospitalId);
        } catch (FeignException.NotFound notFound) {
            throw new BusinessException("Hospital not found: " + hospitalId);
        } catch (FeignException otherError) {
            throw new ServiceUnavailableException(InventoryConstants.ORG_SERVICE_DOWN_MESSAGE, otherError);
        }

        if (!InventoryConstants.ACTIVE_HOSPITAL_STATUS.equals(hospital.getStatus())) {
            throw new BusinessException("Hospital " + hospitalId + " is not active");
        }
        return hospital;
    }

    /**
     * All hospitals by id (for the "hospital is active" eligibility rule and the distance sort).
     * If org-service cannot be reached we return an empty map and log a warning, because the
     * asset list should still open; unknown hospitals are then treated as active.
     */
    public Map<String, HospitalSummary> getHospitalsByIdOrEmpty() {
        Map<String, HospitalSummary> hospitalsById = new HashMap<>();
        try {
            List<HospitalSummary> hospitals = orgServiceClient.listHospitals();
            if (hospitals == null) {
                return hospitalsById;
            }
            for (HospitalSummary hospital : hospitals) {
                hospitalsById.put(hospital.getHospitalId(), hospital);
            }
        } catch (RuntimeException exception) {
            LOGGER.warn("Could not read hospitals from org-service: {}", exception.getMessage());
        }
        return hospitalsById;
    }

    /** The hospital's short code (for example "SJSTC"), or its id when org-service cannot tell us. */
    public String getHospitalCodeOrId(String hospitalId) {
        try {
            HospitalSummary hospital = orgServiceClient.getHospital(hospitalId);
            if (hospital != null && hospital.getHospitalCode() != null) {
                return hospital.getHospitalCode();
            }
        } catch (RuntimeException exception) {
            LOGGER.warn("Could not read hospital {} from org-service: {}", hospitalId, exception.getMessage());
        }
        return hospitalId;
    }

    /**
     * "Calibration due within N days" setting from org-service.
     * If org-service cannot be reached we use app.calibration-warning-days, because a dashboard
     * should still open when org-service is down.
     */
    public int getCalibrationWarningDays() {
        try {
            SettingsSummary settings = orgServiceClient.getSettings();
            if (settings != null && settings.getCalibrationWarningDays() != null) {
                return settings.getCalibrationWarningDays();
            }
        } catch (RuntimeException exception) {
            LOGGER.warn("Could not read settings from org-service, using {} calibration warning days: {}",
                    fallbackCalibrationWarningDays, exception.getMessage());
        }
        return fallbackCalibrationWarningDays;
    }
}
