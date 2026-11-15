import React, { useState, useEffect } from 'react';
import { Plus, Trash2, Edit2, Tag, CreditCard, X } from 'lucide-react';
import { createPackage, deletePackage, getPackages, isCloudflareApiConfigured, updatePackage } from '../lib/cloudflareApi';
import './Packages.css';
import { getLocalStorage, setLocalStorage, onFirebaseUpdate, fetchCollectionFromFirebase, deleteDocFromFirebase } from '../lib/storageSync';

const Packages: React.FC = () => {
  const [packages, setPackages] = useState<any[]>(() => {
    const saved = getLocalStorage<any[]>('samyuktha_packages', []);
    return Array.isArray(saved) ? saved : [];
  });
  
  const [isModalOpen, setIsModalOpen] = useState(false);
  const [editingId, setEditingId] = useState<number | null>(null);
  const [formData, setFormData] = useState({ name: '', type: 'Drop in session', duration: '', price: '', discountedPrice: '', description: '' });

  async function fetchPackages() {
    try {
      if (isCloudflareApiConfigured) {
        const data = await getPackages();
        if (data && data.length > 0) {
          setPackages(data);
          setLocalStorage('samyuktha_packages', data);
          return;
        }
      }
      const backendData = await fetchCollectionFromFirebase('samyuktha_packages', []);
      if (Array.isArray(backendData) && backendData.length > 0) {
        setPackages(backendData);
      }
    } catch (e) {
      console.warn('Failed to fetch packages:', e);
    }
  }

  useEffect(() => {
    fetchPackages();
    
    const syncData = () => {
      const saved = getLocalStorage<any[]>('samyuktha_packages', []);
      if (saved && saved.length > 0) setPackages(saved);
    };

    window.addEventListener('storage', syncData);
    syncData(); // Initial load
    return () => {
      window.removeEventListener('storage', syncData);
    };
  }, []);

  useEffect(() => {
    const unsubscribe = onFirebaseUpdate((event) => {
      if (event.key === 'samyuktha_packages' && Array.isArray(event.data)) {
        setPackages(event.data);
      }
    });
    return unsubscribe;
  }, []);

  const handleOpenModal = (pkg: any = null) => {
    if (pkg) {
      setEditingId(pkg.id);
      setFormData({
        name: pkg.name,
        type: pkg.type,
        duration: pkg.duration,
        price: pkg.price,
        discountedPrice: pkg.discountedPrice || '',
        description: pkg.description || ''
      });
    } else {
      setEditingId(null);
      setFormData({ name: '', type: 'Drop in session', duration: '', price: '', discountedPrice: '', description: '' });
    }
    setIsModalOpen(true);
  };

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!formData.name || !formData.price || !formData.duration) return;

    let newPackages = [...packages];

    try {
      if (editingId) {
        if (isCloudflareApiConfigured) {
          await updatePackage(editingId, {
            name: formData.name,
            type: formData.type,
            duration: formData.duration,
            price: formData.price,
            discounted_price: formData.discountedPrice || null,
            description: formData.description || null,
          });
          newPackages = packages.map(p => p.id === editingId ? { ...p, ...formData } : p);
          setPackages(newPackages);
          setLocalStorage('samyuktha_packages', newPackages);
          setIsModalOpen(false);
          return;
        }
        // Fallback to local storage
        newPackages = packages.map(p => p.id === editingId ? { ...p, ...formData } : p);
      } else {
        if (isCloudflareApiConfigured) {
          const created = await createPackage({
            name: formData.name,
            type: formData.type,
            duration: formData.duration,
            price: formData.price,
            discounted_price: formData.discountedPrice || null,
            description: formData.description || null,
          });
          newPackages = [...packages, { id: created.id, ...formData }];
          setPackages(newPackages);
          setLocalStorage('samyuktha_packages', newPackages);
          setIsModalOpen(false);
          return;
        }

        // Fallback to local storage (Firebase will sync this behind the scenes)
        newPackages = [...packages, { id: Date.now(), ...formData }];
      }
    } catch (e) {
      console.error("Failed to save via API, saving locally instead", e);
      if (editingId) {
        newPackages = packages.map(p => p.id === editingId ? { ...p, ...formData } : p);
      } else {
        newPackages = [...packages, { id: Date.now(), ...formData }];
      }
    }

    setPackages(newPackages);
    setLocalStorage('samyuktha_packages', newPackages);
    setIsModalOpen(false);
  };

  const handleDelete = async (id: number) => {
    const newPackages = packages.filter(p => p.id !== id);
    setPackages(newPackages);
    setLocalStorage('samyuktha_packages', newPackages);
    await deleteDocFromFirebase('samyuktha_packages', id);
    try {
      if (isCloudflareApiConfigured) {
        await deletePackage(id);
      }
    } catch (e) {
      console.error("Failed to delete via API, deleting locally instead", e);
    }
  };

  return (
    <div className="page-container">
      <div className="page-header d-flex justify-between align-center">
        <div>
          <h1 className="page-title">Membership Packages</h1>
          <p className="page-subtitle">Add, edit, and organize the pricing plans offered to your members.</p>
        </div>
        <button className="btn-primary" onClick={() => handleOpenModal()}>
          <Plus size={18} /> Create Package
        </button>
      </div>

      <div className="grid-cards">
        {packages.map(pkg => (
          <div key={pkg.id} className="dashboard-card glass-panel" style={{ padding: '1.5rem', display: 'flex', flexDirection: 'column' }}>
             <div className="d-flex justify-between align-center border-bottom pb-2 mb-3">
               <div className="d-flex align-center gap-2">
                 <Tag size={20} className="text-muted" />
                 <h3 style={{ margin: 0, fontSize: '1.2rem' }}>{pkg.name}</h3>
               </div>
               <div className="d-flex gap-2">
                 <button className="icon-btn-small" onClick={() => handleOpenModal(pkg)} title="Edit Package">
                   <Edit2 size={16} />
                 </button>
                 <button className="icon-btn-small" style={{ color: 'var(--danger)' }} onClick={() => handleDelete(pkg.id)} title="Delete Package">
                   <Trash2 size={16} />
                 </button>
               </div>
             </div>
             <div>
                <p className="text-muted text-sm mb-2">{pkg.type}</p>
                 <div className="d-flex align-center gap-2" style={{fontSize: '1.1rem'}}>
                   <CreditCard size={16} className="text-muted"/> 
                   {pkg.discountedPrice ? (
                     <>
                       <span style={{ textDecoration: 'line-through', color: 'var(--text-muted)', fontWeight: 400, fontSize: '0.9rem' }}>₹{pkg.price}</span>
                       <strong style={{ color: '#10b981' }}>₹{pkg.discountedPrice}</strong>
                     </>
                   ) : (
                     <strong>₹{pkg.price}</strong>
                   )}
                   <span className="text-muted text-sm">/ {pkg.duration}</span>
                 </div>
                 {pkg.discountedPrice && (
                   <div style={{ marginTop: '0.5rem' }}>
                     <span style={{ background: 'rgba(16, 185, 129, 0.15)', color: '#10b981', fontSize: '0.75rem', fontWeight: 600, padding: '0.2rem 0.5rem', borderRadius: '6px' }}>
                       {Math.round(((parseFloat(pkg.price) - parseFloat(pkg.discountedPrice)) / parseFloat(pkg.price)) * 100)}% OFF
                     </span>
                   </div>
                 )}
                 
                 {pkg.description && (
                   <div style={{ marginTop: '1rem', borderTop: '1px solid var(--border)', paddingTop: '0.75rem' }}>
                     <p className="text-sm text-muted mb-1" style={{ fontWeight: 500 }}>Benefits:</p>
                     <div className="package-description" style={{ fontSize: '0.85rem', lineHeight: '1.4' }}>
                       {pkg.description.split('\n').map((line: string, idx: number) => (
                         <div key={idx} style={{ display: 'flex', alignItems: 'flex-start', marginBottom: '0.25rem' }}>
                           <span style={{ marginRight: '0.5rem', color: 'var(--brand-primary)', fontWeight: 'bold', fontSize: '1.2rem', lineHeight: '1' }}>•</span>
                           <span>{line.trim().replace(/^[•\-]\s*/, '')}</span>
                         </div>
                       ))}
                     </div>
                   </div>
                 )}
             </div>
          </div>
        ))}
        {packages.length === 0 && (
          <div style={{ padding: '2rem', color: 'var(--text-muted)', gridColumn: '1 / -1', textAlign: 'center' }}>No packages currently defined. Create your first plan!</div>
        )}
      </div>

      {isModalOpen && (
        <div className="modal-overlay">
          <div className="modal-content">
            <div className="modal-header">
              <h2 className="modal-title">{editingId ? 'Edit Package' : 'Create New Package'}</h2>
              <button className="close-btn" onClick={() => setIsModalOpen(false)}>
                <X size={24} />
              </button>
            </div>
            <form onSubmit={handleSave}>
              <div className="form-group">
                <label>Package Name</label>
                <input 
                  type="text" 
                  className="input-field" 
                  placeholder="e.g. VIP Quarterly"
                  value={formData.name}
                  onChange={e => setFormData({...formData, name: e.target.value})}
                  required
                />
              </div>
              <div className="form-group">
                <label>Plan Structure</label>
                <select 
                  className="input-field"
                  value={formData.type}
                  onChange={e => setFormData({...formData, type: e.target.value})}
                >
                  <option value="Drop in session">Drop in session</option>
                  <option value="Free Trial Session">Free Trial Session</option>
                  <option value="Class Pack">Class Pack</option>
                  <option value="Monthly Package">Monthly Package</option>
                  <option value="Quarterly Package">Quarterly Package</option>
                  <option value="Annual Package">Annual Package</option>
                </select>
              </div>
              <div className="form-group">
                <label>Duration / Sessions (e.g. '1 Month' or '10 Classes')</label>
                <input 
                  type="text" 
                  className="input-field" 
                  placeholder="e.g. 3 Months"
                  value={formData.duration}
                  onChange={e => setFormData({...formData, duration: e.target.value})}
                  required
                />
              </div>
              <div style={{display: 'flex', gap: '1rem', width: '100%'}}>
                <div className="form-group" style={{flex: 1}}>
                  <label>Regular Price (₹)</label>
                  <input
                    type="number"
                    className="input-field"
                    value={formData.price}
                    onChange={e => setFormData({...formData, price: e.target.value})}
                    required
                    min="0"
                  />
                </div>
                <div className="form-group" style={{flex: 1}}>
                  <label>Discounted Price (₹)</label>
                  <input
                    type="number"
                    className="input-field"
                    placeholder="Optional"
                    value={formData.discountedPrice}
                    onChange={e => setFormData({...formData, discountedPrice: e.target.value})}
                    min="0"
                  />
                </div>
              </div>
              <div className="form-group">
                <label>Description (Bullet Points - One per line)</label>
                <textarea
                  className="input-field"
                  placeholder="• Unlimited yoga classes
• Access to all studio facilities
• Free towel service"
                  value={formData.description}
                  onChange={e => setFormData({...formData, description: e.target.value})}
                  rows={4}
                  style={{resize: 'vertical'}}
                />
                <small className="text-muted">Use bullet points (•) or hyphens (-) to list package benefits. Each line will be displayed as a separate bullet point.</small>
              </div>
              <div className="modal-actions">
                <button type="button" className="btn-secondary" onClick={() => setIsModalOpen(false)}>Cancel</button>
                <button type="submit" className="btn-primary">Save Package</button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};

export default Packages;
