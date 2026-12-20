import { useEffect, useState } from 'react';
import Tabs from '../../components/common/Tabs';
import FilterBar from '../../components/common/FilterBar';
import Pagination from '../../components/common/Pagination';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import CatalogReadinessModal from '../../components/domain/CatalogReadinessModal';
import CatalogItemCard from './CatalogItemCard';
import * as catalogService from '../../services/catalogService';
import * as cartService from '../../services/cartService';
import { useHospitals } from '../../hooks/useHospitals';
import { useToast } from '../../hooks/useToast';
import { CATALOG_CARDS_PER_PAGE, RENTAL_CATEGORY_OPTIONS, getRentalCategoryLabel } from '../../constants/rental';
import { SEARCH_DELAY_MS, TOAST_TYPES } from '../../constants/uiSettings';
import { getActiveItems } from '../../utils/lookups';
import { getPageItems, getSafePage } from '../../utils/pagination';
import './RenterCatalogPage.css';

// The two tabs: only bookable equipment (default), or every published item with its readiness.
const CATALOG_TABS = {
  BOOKABLE: 'BOOKABLE',
  ALL: 'ALL',
};

const TAB_LIST = [
  { key: CATALOG_TABS.BOOKABLE, label: 'Browse Rentable Equipment' },
  { key: CATALOG_TABS.ALL, label: 'All Equipment & Readiness' },
];

const EMPTY_FILTERS = { search: '', category: '', hospitalId: '' };

// Builds the filter fields of the grey filter bar (the hospital list comes from the API).
function buildFilterFields(hospitalList) {
  const categoryOptions = RENTAL_CATEGORY_OPTIONS.map((category) => ({ value: category, label: getRentalCategoryLabel(category) }));
  const hospitalOptions = getActiveItems(hospitalList).map((hospital) => ({ value: hospital.hospitalId, label: hospital.hospitalName }));
  return [
    { name: 'search', label: 'Search', type: 'search', placeholder: 'Search equipment, ID or manufacturer...' },
    { name: 'category', label: 'Category', type: 'select', allLabel: 'All Categories', options: categoryOptions },
    { name: 'hospitalId', label: 'Owning Hospital', type: 'select', allLabel: 'All Hospitals', options: hospitalOptions },
  ];
}

// Returns a copy of the list where one item is marked as "in the cart".
function markItemInCart(catalogList, catalogItemId) {
  return catalogList.map((item) => {
    if (item.catalogItemId === catalogItemId) {
      return { ...item, inCart: true };
    }
    return item;
  });
}

/**
 * Browse Equipment ("/renter/catalog"), ported from EquipCare_Updated/external-renter/catalog-preview.html.
 * Card grid of published rental equipment with filters, "Add to Cart", the readiness window and a link
 * to the details page (where the rental request is sent). Filtering is done by the server.
 */
function RenterCatalogPage() {
  const { showToast } = useToast();
  const { hospitalList } = useHospitals();

  const [activeTab, setActiveTab] = useState(CATALOG_TABS.BOOKABLE);
  const [filterValues, setFilterValues] = useState(EMPTY_FILTERS);
  // The search text is sent to the server only after the user stops typing.
  const [appliedSearch, setAppliedSearch] = useState('');
  const [reloadCounter, setReloadCounter] = useState(0);

  const [catalogList, setCatalogList] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [currentPage, setCurrentPage] = useState(1);

  const [readinessItem, setReadinessItem] = useState(null);
  const [addingItemId, setAddingItemId] = useState(null);

  useEffect(() => {
    const timerId = setTimeout(() => setAppliedSearch(filterValues.search.trim()), SEARCH_DELAY_MS);
    return () => clearTimeout(timerId);
  }, [filterValues.search]);

  useEffect(() => {
    // Ignore an older answer that arrives after a newer filter was chosen.
    let isLatestRequest = true;

    async function loadCatalog() {
      try {
        setIsLoading(true);
        setLoadError('');
        const catalogItems = await catalogService.getCatalog({
          category: filterValues.category,
          hospitalId: filterValues.hospitalId,
          search: appliedSearch,
          bookableOnly: activeTab === CATALOG_TABS.BOOKABLE,
        });
        if (isLatestRequest) {
          setCatalogList(catalogItems);
        }
      } catch (error) {
        if (isLatestRequest) {
          setLoadError(error.message);
        }
      } finally {
        if (isLatestRequest) {
          setIsLoading(false);
        }
      }
    }

    loadCatalog();
    return () => {
      isLatestRequest = false;
    };
  }, [activeTab, filterValues.category, filterValues.hospitalId, appliedSearch, reloadCounter]);

  function handleFilterChange(fieldName, newValue) {
    setFilterValues({ ...filterValues, [fieldName]: newValue });
    setCurrentPage(1);
  }

  function handleTabChange(tabKey) {
    setActiveTab(tabKey);
    setCurrentPage(1);
  }

  async function handleAddToCart(catalogItem) {
    try {
      setAddingItemId(catalogItem.catalogItemId);
      await cartService.addToCart(catalogItem.catalogItemId);
      setCatalogList(markItemInCart(catalogList, catalogItem.catalogItemId));
      showToast(catalogItem.displayName + ' added to your cart.');
    } catch (error) {
      showToast(error.message, TOAST_TYPES.ERROR);
    } finally {
      setAddingItemId(null);
    }
  }

  function renderGrid() {
    if (isLoading) {
      return <Loader text="Loading rental equipment..." />;
    }
    if (loadError) {
      return <ErrorMessage message={loadError} onRetry={() => setReloadCounter(reloadCounter + 1)} />;
    }
    if (catalogList.length === 0) {
      return (
        <div className="card empty-state">
          <p>No rental equipment matches your filters right now.</p>
        </div>
      );
    }

    const safePage = getSafePage(currentPage, catalogList.length, CATALOG_CARDS_PER_PAGE);
    const cardsOnThisPage = getPageItems(catalogList, safePage, CATALOG_CARDS_PER_PAGE);
    return (
      <div className="renter-catalog-results">
        <div className="grid-3">
          {cardsOnThisPage.map((catalogItem) => (
            <CatalogItemCard key={catalogItem.catalogItemId} catalogItem={catalogItem}
              isAddingToCart={addingItemId === catalogItem.catalogItemId}
              onShowReadiness={setReadinessItem} onAddToCart={handleAddToCart} />
          ))}
        </div>
        <Pagination currentPage={safePage} totalItems={catalogList.length} pageSize={CATALOG_CARDS_PER_PAGE}
          onPageChange={setCurrentPage} itemName="units" />
      </div>
    );
  }

  return (
    <>
      <div className="card">
        <Tabs tabList={TAB_LIST} activeKey={activeTab} onChange={handleTabChange} />
        <FilterBar fields={buildFilterFields(hospitalList)} values={filterValues} onChange={handleFilterChange} />
      </div>

      {renderGrid()}

      <CatalogReadinessModal catalogItem={readinessItem} onClose={() => setReadinessItem(null)} />
    </>
  );
}

export default RenterCatalogPage;
