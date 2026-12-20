package com.equipcare.logistics.service;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.common.exception.ForbiddenException;
import com.equipcare.common.security.AuthenticatedUser;
import com.equipcare.common.security.CurrentUserHelper;
import com.equipcare.logistics.constants.LogisticsConstants;
import com.equipcare.logistics.entity.LogisticsJob;
import com.equipcare.logistics.enums.JobType;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * One place for "who may see / touch which delivery". The user, role and hospital always come from the
 * login token, never from what React sends.
 *   - Logistics and Group Admin: everything.
 *   - The RECEIVER of a delivery (holds the OTP): the renter for a RENTAL_DELIVERY,
 *     the Hospital Manager of the owning hospital for a RETURN_PICKUP.
 *   - A renter may follow both legs of their own rentals, a Hospital Manager those of their hospital.
 */
@Component
public class LogisticsAccessGuard {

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

    /** True for the receiver of this job's delivery (the person who holds the OTP). */
    public boolean isReceiver(LogisticsJob job) {
        if (job.getJobType() == JobType.RENTAL_DELIVERY) {
            return isExternalRenter() && Objects.equals(currentUserId(), job.getReceiverUserId());
        }
        return isHospitalManager() && Objects.equals(ownHospitalIdOrNull(), job.getHospitalId());
    }

    /** 403 unless the current user is the receiver of this job's delivery. */
    public void checkIsReceiver(LogisticsJob job) {
        if (!isReceiver(job)) {
            throw new ForbiddenException(LogisticsConstants.NOT_RECEIVER_MESSAGE);
        }
    }

    /** Logistics / admin see everything; renters their own rentals; Hospital Managers their hospital's. */
    public boolean canFollowRental(LogisticsJob job) {
        if (isExternalRenter()) {
            return Objects.equals(currentUserId(), job.getRenterId());
        }
        if (isHospitalManager()) {
            return Objects.equals(ownHospitalId(), job.getHospitalId());
        }
        return true;
    }

    /** For one delivery: logistics / admin, or the receiver of that delivery. */
    public void checkCanSeeDelivery(LogisticsJob job) {
        boolean isCentralRole = !isExternalRenter() && !isHospitalManager();
        if (isCentralRole || isReceiver(job)) {
            return;
        }
        throw new ForbiddenException(LogisticsConstants.NOT_OWN_DELIVERY_MESSAGE);
    }

    /** The hospital in the login token. A Hospital Manager without a hospital cannot do anything. */
    public String ownHospitalId() {
        String hospitalId = ownHospitalIdOrNull();
        if (hospitalId == null) {
            throw new ForbiddenException(LogisticsConstants.NO_HOSPITAL_ON_ACCOUNT_MESSAGE);
        }
        return hospitalId;
    }

    private String ownHospitalIdOrNull() {
        String hospitalId = currentUser().getHospitalId();
        if (hospitalId == null || hospitalId.isBlank()) {
            return null;
        }
        return hospitalId;
    }
}
