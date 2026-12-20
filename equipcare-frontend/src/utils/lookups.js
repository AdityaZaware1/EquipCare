// Helpers to find one item in a list by its id, and show its name.
// Used by tables that only have ids (for example an employee has roleId and hospitalId).

import { CENTRAL_WAREHOUSE_NAME, CENTRAL_WAREHOUSE_CODE } from '../constants/inventory';
import { RECORD_STATUS } from '../constants/statuses';

export function findById(list, idFieldName, idValue) {
  for (const item of list) {
    if (item[idFieldName] === idValue) {
      return item;
    }
  }
  return null;
}

// Role name for a roleId, or the id itself if the role is not in the list.
export function getRoleName(roleList, roleId) {
  const role = findById(roleList, 'roleId', roleId);
  if (role) {
    return role.roleName;
  }
  return roleId;
}

// Hospital name for a hospitalId. No hospital means the user works for the central organization.
export function getHospitalName(hospitalList, hospitalId) {
  if (!hospitalId) {
    return 'Central Organization';
  }
  const hospital = findById(hospitalList, 'hospitalId', hospitalId);
  if (hospital) {
    return hospital.hospitalName;
  }
  return hospitalId;
}

// Full name for a userId, or the id itself if the user is not in the list.
export function getUserName(userList, userId) {
  const user = findById(userList, 'userId', userId);
  if (user) {
    return user.fullName;
  }
  return userId;
}

// Builds a sorted list of the different values of one field, for filter dropdowns.
export function getUniqueValues(list, fieldName) {
  const uniqueValues = [];
  for (const item of list) {
    const value = item[fieldName];
    if (value && !uniqueValues.includes(value)) {
      uniqueValues.push(value);
    }
  }
  uniqueValues.sort();
  return uniqueValues;
}

// Where an asset is: hospital name, or "Central Warehouse" when hospitalId is null.
export function getLocationName(hospitalList, hospitalId) {
  if (!hospitalId) {
    return CENTRAL_WAREHOUSE_NAME;
  }
  const hospital = findById(hospitalList, 'hospitalId', hospitalId);
  if (hospital) {
    return hospital.hospitalName;
  }
  return hospitalId;
}

// Short code of an asset's location: hospital code, or "CENTRAL" when hospitalId is null.
export function getLocationCode(hospitalList, hospitalId) {
  if (!hospitalId) {
    return CENTRAL_WAREHOUSE_CODE;
  }
  const hospital = findById(hospitalList, 'hospitalId', hospitalId);
  if (hospital) {
    return hospital.hospitalCode;
  }
  return hospitalId;
}

// Only the items whose status is ACTIVE (for dropdowns of hospitals, categories, models).
export function getActiveItems(list) {
  return list.filter((item) => item.status === RECORD_STATUS.ACTIVE);
}
