package com.equipcare.rental.service;

import com.equipcare.rental.client.OrgServiceClient;
import com.equipcare.rental.constants.RentalConstants;
import com.equipcare.rental.dto.HospitalDetails;
import com.equipcare.rental.dto.HospitalSummary;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Asks org-service for the hospitals (names and codes shown in the rental lists, addresses for logistics jobs). */
@Service
public class OrgLookupService {

    private static final Logger LOGGER = LoggerFactory.getLogger(OrgLookupService.class);

    private final OrgServiceClient orgServiceClient;

    public OrgLookupService(OrgServiceClient orgServiceClient) {
        this.orgServiceClient = orgServiceClient;
    }

    /**
     * All hospitals by id, asked ONCE per list. If org-service cannot be reached we return an empty map
     * and log a warning: the list still opens, only without hospital names.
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

    /**
     * The hospital's address for a logistics job, for example "St. Jude Surgical & Trauma Center, 12 MG Road, Pune".
     * If org-service cannot be reached we log a warning and use the hospital id: the job is still created,
     * and the driver can look the hospital up.
     */
    public String describeHospitalAddress(String hospitalId) {
        if (hospitalId == null) {
            return null;
        }
        try {
            HospitalDetails hospital = orgServiceClient.getHospital(hospitalId);
            if (hospital == null) {
                return hospitalId;
            }
            List<String> parts = new ArrayList<>();
            addIfPresent(parts, hospital.getHospitalName());
            addIfPresent(parts, hospital.getAddress());
            addIfPresent(parts, hospital.getCity());
            addIfPresent(parts, hospital.getState());
            if (parts.isEmpty()) {
                return hospitalId;
            }
            return String.join(RentalConstants.ADDRESS_SEPARATOR, parts);
        } catch (RuntimeException exception) {
            LOGGER.warn("Could not read hospital {} from org-service: {}", hospitalId, exception.getMessage());
            return hospitalId;
        }
    }

    private void addIfPresent(List<String> parts, String value) {
        if (value != null && !value.isBlank()) {
            parts.add(value.trim());
        }
    }
}
