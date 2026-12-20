package com.equipcare.auth.service;

import com.equipcare.auth.client.OrgServiceClient;
import com.equipcare.auth.constants.AuthConstants;
import com.equipcare.auth.dto.RoleSummary;
import com.equipcare.common.constants.RoleConstants;
import com.equipcare.common.exception.BusinessException;
import com.equipcare.common.exception.ServiceUnavailableException;
import feign.FeignException;
import org.springframework.stereotype.Service;

/**
 * Asks org-service (over OpenFeign) whether a role or hospital may be given to an employee.
 *
 * Roles and hospitals live in org-service's database, so auth-service cannot check them itself.
 */
@Service
public class OrgValidationService {

    private static final String ACTIVE_STATUS = "ACTIVE";

    private final OrgServiceClient orgServiceClient;

    public OrgValidationService(OrgServiceClient orgServiceClient) {
        this.orgServiceClient = orgServiceClient;
    }

    /** The role must exist, be ACTIVE, and must not be the external renter role. */
    public void checkRoleCanBeAssigned(String roleId) {
        if (RoleConstants.EXTERNAL_RENTER.equals(roleId)) {
            throw new BusinessException(AuthConstants.RENTER_ROLE_NOT_ALLOWED_MESSAGE);
        }

        RoleSummary role;
        try {
            role = orgServiceClient.getRole(roleId);
        } catch (FeignException.NotFound notFound) {
            throw new BusinessException("Role not found: " + roleId);
        } catch (FeignException otherError) {
            throw new ServiceUnavailableException(AuthConstants.ORG_SERVICE_DOWN_MESSAGE, otherError);
        }

        if (!ACTIVE_STATUS.equals(role.getStatus())) {
            throw new BusinessException("Role is not active: " + roleId);
        }
    }

    /** The hospital must exist in org-service. */
    public void checkHospitalExists(String hospitalId) {
        try {
            orgServiceClient.getHospital(hospitalId);
        } catch (FeignException.NotFound notFound) {
            throw new BusinessException("Hospital not found: " + hospitalId);
        } catch (FeignException otherError) {
            throw new ServiceUnavailableException(AuthConstants.ORG_SERVICE_DOWN_MESSAGE, otherError);
        }
    }
}
