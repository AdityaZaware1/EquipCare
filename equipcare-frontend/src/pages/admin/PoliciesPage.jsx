import { useEffect, useState } from 'react';
import Modal from '../../components/common/Modal';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import PolicyForm from './PolicyForm';
import * as settingsService from '../../services/settingsService';
import { useToast } from '../../hooks/useToast';
import { formatCodeAsWords, formatDateTime } from '../../utils/format';

// Text for the yes/no policies, same wording as the prototype.
function getExternalRentalText(isEnabled) {
  if (isEnabled) {
    return 'Enabled (Hospital-Scoped)';
  }
  return 'Disabled';
}

function getAutoReturnText(isEnabled) {
  if (isEnabled) {
    return 'Yes';
  }
  return 'Disabled (Centralized Ownership)';
}

// Builds the list of { label, value } rows shown in the read-only view.
function buildPolicyRows(settings) {
  return [
    { label: 'Organization Name', value: settings.organizationName },
    { label: 'Ownership Model', value: formatCodeAsWords(settings.ownershipModel) },
    { label: 'External Rental Marketplace', value: getExternalRentalText(settings.externalRentalEnabled) },
    { label: 'Auto-Return on Transfer', value: getAutoReturnText(settings.autoReturnOnTransfer) },
    { label: 'Calibration Warning Window', value: settings.calibrationWarningDays + ' days' },
    { label: 'Cost Allocation Policy', value: formatCodeAsWords(settings.costAllocationPolicy) },
    {
      label: 'Default Pool Ratios',
      value:
        'Fixed Reserve ' + settings.poolRatioFixedReserve + '% · Internal Sharing ' +
        settings.poolRatioInternalSharing + '% · Rental ' + settings.poolRatioRental + '%',
    },
    { label: 'Central Storage', value: settings.centralStorageName },
    { label: 'Last Updated', value: formatDateTime(settings.updatedAt) + ' by ' + (settings.updatedBy || '—') },
  ];
}

/**
 * Platform Policies ("/admin/policies"), ported from EquipCare_Updated/group-admin/policies.*
 * Shows the organization settings, and the admin can edit them.
 */
function PoliciesPage() {
  const { showToast } = useToast();

  const [settings, setSettings] = useState(null);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [isFormOpen, setIsFormOpen] = useState(false);

  useEffect(() => {
    loadSettings();
  }, []);

  async function loadSettings() {
    try {
      setIsLoading(true);
      setLoadError('');
      const currentSettings = await settingsService.getSettings();
      setSettings(currentSettings);
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setIsLoading(false);
    }
  }

  function handleSettingsSaved(savedSettings) {
    setSettings(savedSettings);
    setIsFormOpen(false);
    showToast('Platform policies saved.');
  }

  return (
    <div className="card">
      <div className="card-header">
        <h2 className="card-title">Organization Governance Configuration</h2>
        {settings && (
          <button type="button" className="btn btn-primary btn-sm" onClick={() => setIsFormOpen(true)}>
            Edit Policies
          </button>
        )}
      </div>

      <div className="card-body">
        {isLoading && <Loader text="Loading policies..." />}
        <ErrorMessage message={loadError} onRetry={loadSettings} />

        {!isLoading && settings && (
          <div className="kv-grid">
            {buildPolicyRows(settings).map((row) => (
              <div key={row.label} className="kv-item">
                <div className="kv-label">{row.label}</div>
                <div className="kv-val">{row.value}</div>
              </div>
            ))}
          </div>
        )}
      </div>

      <Modal title="Edit Platform Policies" isOpen={isFormOpen} onClose={() => setIsFormOpen(false)}>
        <PolicyForm settings={settings} onSaved={handleSettingsSaved} onCancel={() => setIsFormOpen(false)} />
      </Modal>
    </div>
  );
}

export default PoliciesPage;
