import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import DataTable from '../../components/common/DataTable';
import StatusBadge from '../../components/common/StatusBadge';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import NotBookableReasons from '../../components/domain/NotBookableReasons';
import RenterProfileForm from './RenterProfileForm';
import * as renterProfileService from '../../services/renterProfileService';
import * as cartService from '../../services/cartService';
import { useToast } from '../../hooks/useToast';
import { RENTER_PATHS, buildCatalogItemPath } from '../../constants/menus';
import { getBookableState, getRentalCategoryLabel } from '../../constants/rental';
import { TOAST_TYPES } from '../../constants/uiSettings';
import { formatCurrency } from '../../utils/format';

/**
 * My Profile & Cart ("/renter/profile"), ported from EquipCare_Updated/external-renter/profile-cart.html.
 * Top: the renter's own profile (edit + save). Bottom: the saved cart, with "Request" (opens the details page
 * where the request is sent) and "Remove". The server removes an item from the cart when it is requested.
 */
function RenterProfilePage() {
  const { showToast } = useToast();

  const [profile, setProfile] = useState(null);
  const [isProfileLoading, setIsProfileLoading] = useState(true);
  const [profileError, setProfileError] = useState('');

  const [cartList, setCartList] = useState([]);
  const [isCartLoading, setIsCartLoading] = useState(true);
  const [cartError, setCartError] = useState('');
  const [removingItemId, setRemovingItemId] = useState(null);

  useEffect(() => {
    loadProfile();
    loadCart();
  }, []);

  async function loadProfile() {
    try {
      setIsProfileLoading(true);
      setProfileError('');
      const myProfile = await renterProfileService.getMyProfile();
      setProfile(myProfile);
    } catch (error) {
      setProfileError(error.message);
    } finally {
      setIsProfileLoading(false);
    }
  }

  async function loadCart() {
    try {
      setIsCartLoading(true);
      setCartError('');
      const cartItems = await cartService.getCart();
      setCartList(cartItems);
    } catch (error) {
      setCartError(error.message);
    } finally {
      setIsCartLoading(false);
    }
  }

  function handleProfileSaved(savedProfile) {
    setProfile(savedProfile);
    showToast('Profile updated successfully.');
  }

  async function handleRemove(catalogItem) {
    try {
      setRemovingItemId(catalogItem.catalogItemId);
      await cartService.removeFromCart(catalogItem.catalogItemId);
      setCartList(cartList.filter((item) => item.catalogItemId !== catalogItem.catalogItemId));
      showToast(catalogItem.displayName + ' removed from your cart.');
    } catch (error) {
      showToast(error.message, TOAST_TYPES.ERROR);
    } finally {
      setRemovingItemId(null);
    }
  }

  const cartColumns = [
    {
      key: 'displayName',
      label: 'Equipment',
      render: (item) => (
        <span>
          <strong>{item.displayName}</strong> <span className="small-text muted-text">({item.hospitalName})</span>
          <div className="small-text muted-text mono">{item.catalogItemId}</div>
        </span>
      ),
    },
    { key: 'rentalCategory', label: 'Category', render: (item) => getRentalCategoryLabel(item.rentalCategory) },
    { key: 'dailyRate', label: 'Rental Cost', render: (item) => formatCurrency(item.dailyRate) + ' / Day' },
    {
      key: 'bookable',
      label: 'Availability',
      render: (item) => (
        <span>
          <StatusBadge status={getBookableState(item)} />
          <NotBookableReasons catalogItem={item} />
        </span>
      ),
    },
    {
      key: 'actions',
      label: 'Actions',
      render: (item) => (
        <div className="table-actions">
          {item.bookable && (
            <Link to={buildCatalogItemPath(item.catalogItemId)} className="btn btn-primary btn-xs">Request</Link>
          )}
          <button type="button" className="btn btn-secondary btn-xs" disabled={removingItemId === item.catalogItemId}
            onClick={() => handleRemove(item)}>
            Remove
          </button>
        </div>
      ),
    },
  ];

  return (
    <>
      {isProfileLoading && <Loader text="Loading your profile..." />}
      {profileError && <ErrorMessage message={profileError} onRetry={loadProfile} />}
      {profile && <RenterProfileForm profile={profile} onSaved={handleProfileSaved} />}

      <div className="card">
        <div className="card-header">
          <h2 className="card-title">My Cart ({cartList.length})</h2>
          <Link to={RENTER_PATHS.CATALOG} className="btn btn-secondary btn-sm">Add More Equipment</Link>
        </div>
        {isCartLoading && <Loader text="Loading your cart..." />}
        {cartError && (
          <div className="card-body">
            <ErrorMessage message={cartError} onRetry={loadCart} />
          </div>
        )}
        {!isCartLoading && !cartError && (
          <DataTable columns={cartColumns} rows={cartList} rowKey="catalogItemId" emptyText="Your cart is empty." />
        )}
      </div>
    </>
  );
}

export default RenterProfilePage;
