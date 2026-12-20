package com.equipcare.rental.service;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.common.exception.ForbiddenException;
import com.equipcare.common.security.AuthenticatedUser;
import com.equipcare.common.security.CurrentUserHelper;
import com.equipcare.rental.constants.RentalConstants;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * One place for "who may see / touch which rental data". The user, role and hospital always come from
 * the login token, never from what React sends.
 *   - External Renter: only their own cart, requests and rentals.
 *   - Hospital Manager: only their own hospital.
 *   - Inventory Manager, Group Admin (and Logistics for rentals): everything.
 */
@Component
public class RentalAccessGuard {

    public AuthenticatedUser currentUser() {
        return CurrentUserHelper.getCurrentUser();
    }

    public String currentUserId() {
        return currentUser().getUserId();
    }

    public boolean isExternalRenter() {
        return RoleConstants.EXTERNAL_RENTER.equals(currentUser().getRoleId());
    }

    public boolean isHospitalManager() {
        return RoleConstants.HOSPITAL_MANAGER.equals(currentUser().getRoleId());
    }

    /** The hospital in the login token. A Hospital Manager without a hospital cannot do anything. */
    public String getOwnHospitalId() {
        String hospitalId = currentUser().getHospitalId();
        if (hospitalId == null || hospitalId.isBlank()) {
            throw new ForbiddenException(RentalConstants.NO_HOSPITAL_ON_ACCOUNT_MESSAGE);
        }
        return hospitalId;
    }

    /** True when the logged-in Hospital Manager belongs to this hospital. */
    public boolean isOwnHospital(String hospitalId) {
        return Objects.equals(getOwnHospitalId(), hospitalId);
    }

    /** 403 (with the given message) unless the logged-in Hospital Manager belongs to this hospital. */
    public void checkOwnHospital(String hospitalId, String forbiddenMessage) {
        if (!isOwnHospital(hospitalId)) {
            throw new ForbiddenException(forbiddenMessage);
        }
    }

    /**
     * True when the current user may see a request / rental of this renter and hospital:
     * renters their own, Hospital Managers their hospital's, everyone else (central roles) all.
     */
    public boolean canSee(String renterId, String hospitalId) {
        if (isExternalRenter()) {
            return Objects.equals(currentUserId(), renterId);
        }
        if (isHospitalManager()) {
            return isOwnHospital(hospitalId);
        }
        return true;
    }

    /** True when the logged-in user is the renter of this rental. */
    public boolean isOwnRenter(String renterId) {
        return isExternalRenter() && Objects.equals(currentUserId(), renterId);
    }

    /** 403 (with the given message) unless the logged-in user is this renter. */
    public void checkOwnRenter(String renterId, String forbiddenMessage) {
        if (!isOwnRenter(renterId)) {
            throw new ForbiddenException(forbiddenMessage);
        }
    }

    /** True when the logged-in user is a Hospital Manager of this hospital (false for every other role). */
    public boolean isHospitalManagerOf(String hospitalId) {
        if (!isHospitalManager()) {
            return false;
        }
        String ownHospitalId = currentUser().getHospitalId();
        return ownHospitalId != null && Objects.equals(ownHospitalId, hospitalId);
    }
}
