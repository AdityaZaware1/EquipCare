/**
 * A row of tab buttons. The page decides what to show for the active tab.
 *
 * Usage:
 *   const tabList = [
 *     { key: 'categories', label: 'Categories (8)' },
 *     { key: 'models', label: 'Equipment Models (11)' },
 *   ];
 *   <Tabs tabList={tabList} activeKey={activeTab} onChange={setActiveTab} />
 *   {activeTab === 'categories' && <CategoriesTable />}
 *
 * Props:
 *   tabList   -> list of { key, label }
 *   activeKey -> key of the selected tab
 *   onChange  -> called with the key of the clicked tab
 *   className -> optional extra CSS class for the bar
 */
function Tabs({ tabList, activeKey, onChange, className = '' }) {
  return (
    <div className={'tabs-bar ' + className} role="tablist">
      {tabList.map((tab) => (
        <button
          key={tab.key}
          type="button"
          role="tab"
          aria-selected={tab.key === activeKey}
          className={tab.key === activeKey ? 'tab-btn active' : 'tab-btn'}
          onClick={() => onChange(tab.key)}
        >
          {tab.label}
        </button>
      ))}
    </div>
  );
}

export default Tabs;
