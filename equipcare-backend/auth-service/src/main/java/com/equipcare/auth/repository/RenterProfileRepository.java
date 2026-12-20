package com.equipcare.auth.repository;

import com.equipcare.auth.entity.RenterProfile;
import org.springframework.data.jpa.repository.JpaRepository;

/** Database access for auth.renter_profile. */
public interface RenterProfileRepository extends JpaRepository<RenterProfile, String> {
}
