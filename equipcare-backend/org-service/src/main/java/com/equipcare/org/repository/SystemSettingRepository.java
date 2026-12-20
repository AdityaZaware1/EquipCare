package com.equipcare.org.repository;

import com.equipcare.org.entity.SystemSetting;
import org.springframework.data.jpa.repository.JpaRepository;

/** Database access for org.system_setting (one row only). */
public interface SystemSettingRepository extends JpaRepository<SystemSetting, Integer> {
}
