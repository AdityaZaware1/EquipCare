package com.equipcare.maintenance.service;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.common.exception.ForbiddenException;
import com.equipcare.common.security.AuthenticatedUser;
import com.equipcare.common.security.CurrentUserHelper;
import com.equipcare.maintenance.constants.MaintenanceConstants;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * One place for the rule "a Hospital Manager only sees and touches their own hospital".
 * The hospital always comes from the login token, never from what React sends.
 */
@Component
public class HospitalAccessGuard {

    public boolean isHospitalManager() {
        return RoleConstants.HOSPITAL_MANAGER.equals(CurrentUserHelper.getCurrentUser().getRoleId());
    }

    public boolean isExternalRenter() {
        return RoleConstants.EXTERNAL_RENTER.equals(CurrentUserHelper.getCurrentUser().getRoleId());
    }

    /** Throws 403 when a Hospital Manager touches something of another hospital. Other roles pass. */
    public void checkOwnHospital(String hospitalId) {
        if (!isHospitalManager()) {
            return;
        }
        if (!Objects.equals(getOwnHospitalId(), hospitalId)) {
            throw new ForbiddenException(MaintenanceConstants.OTHER_HOSPITAL_ASSET_MESSAGE);
        }
    }

    /** True when the row may be shown: everyone sees everything, a Hospital Manager only their hospital. */
    public boolean canSeeHospital(String hospitalId) {
        if (!isHospitalManager()) {
            return true;
        }
        return Objects.equals(getOwnHospitalId(), hospitalId);
    }

    /** The hospital in the login token. A Hospital Manager without a hospital cannot do anything. */
    public String getOwnHospitalId() {
        AuthenticatedUser currentUser = CurrentUserHelper.getCurrentUser();
        String hospitalId = currentUser.getHospitalId();
        if (hospitalId == null || hospitalId.isBlank()) {
            throw new ForbiddenException(MaintenanceConstants.NO_HOSPITAL_ON_ACCOUNT_MESSAGE);
        }
        return hospitalId;
    }
}
