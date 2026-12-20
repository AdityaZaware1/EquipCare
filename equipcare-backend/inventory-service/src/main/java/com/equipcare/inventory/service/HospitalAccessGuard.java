package com.equipcare.inventory.service;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.common.exception.ForbiddenException;
import com.equipcare.common.security.AuthenticatedUser;
import com.equipcare.common.security.CurrentUserHelper;
import com.equipcare.inventory.constants.InventoryConstants;
import com.equipcare.inventory.entity.EquipmentAsset;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * One place for the rule "a Hospital Manager only sees their own hospital".
 *
 * The hospital always comes from the login token (never from what React sends),
 * so a Hospital Manager cannot look at another branch by changing the URL.
 */
@Component
public class HospitalAccessGuard {

    /** True if the logged-in user is a Hospital Manager. */
    public boolean isHospitalManager() {
        AuthenticatedUser currentUser = CurrentUserHelper.getCurrentUser();
        return RoleConstants.HOSPITAL_MANAGER.equals(currentUser.getRoleId());
    }

    /**
     * The hospital filter to really use:
     * - Hospital Manager: always their own hospital (whatever React sent).
     * - Everyone else: what React sent (may be null = all hospitals).
     */
    public String resolveHospitalFilter(String requestedHospitalId) {
        if (isHospitalManager()) {
            return getOwnHospitalId();
        }
        return requestedHospitalId;
    }

    /** Throws 403 if a Hospital Manager tries to open an asset of another hospital. */
    public void checkCanAccessAsset(EquipmentAsset asset) {
        if (!isHospitalManager()) {
            return;
        }
        String ownHospitalId = getOwnHospitalId();
        if (!Objects.equals(ownHospitalId, asset.getCurrentHospitalId())) {
            throw new ForbiddenException(InventoryConstants.OTHER_HOSPITAL_ASSET_MESSAGE);
        }
    }

    /**
     * Throws 403 (with the given message) if a Hospital Manager touches something of another hospital,
     * for example a request of another branch. Other roles are not limited here.
     */
    public void checkOwnHospital(String hospitalId, String forbiddenMessage) {
        if (!isHospitalManager()) {
            return;
        }
        if (!Objects.equals(getOwnHospitalId(), hospitalId)) {
            throw new ForbiddenException(forbiddenMessage);
        }
    }

    /** The hospital in the login token. A Hospital Manager without a hospital cannot see anything. */
    public String getOwnHospitalId() {
        String hospitalId = CurrentUserHelper.getCurrentUser().getHospitalId();
        if (hospitalId == null || hospitalId.isBlank()) {
            throw new ForbiddenException(InventoryConstants.NO_HOSPITAL_ON_ACCOUNT_MESSAGE);
        }
        return hospitalId;
    }
}
