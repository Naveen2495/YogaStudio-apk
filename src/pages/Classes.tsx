import React, { useState, useEffect } from 'react';
import { Plus, Trash2, Clock, Users, X, Activity, Edit2 } from 'lucide-react';
import './Classes.css';
import { getLocalStorage, setLocalStorage, onFirebaseUpdate, fetchCollectionFromFirebase, deleteDocFromFirebase } from '../lib/storageSync';

const DAYS_OF_WEEK = ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'];

const Classes: React.FC = () => {
  const [isModalOpen, setIsModalOpen] = useState(false);
  const [editingId, setEditingId] = useState<number | null>(null);
  const [newClass, setNewClass] = useState({ 
    name: '', 
    instructor: '', 
    startTime: '08:00', 
    days: [] as string[],
    capacity: 20 
  });
  
  const [classes, setClasses] = useState<any[]>(() => {
    const saved = getLocalStorage<any[]>('samyuktha_classes', []);
    return Array.isArray(saved) ? saved : [];
  });

  const isInitialMount = React.useRef(true);

  useEffect(() => {
    if (isInitialMount.current) {
      isInitialMount.current = false;
      return;
    }
    setLocalStorage('samyuktha_classes', classes);
  }, [classes]);

  useEffect(() => {
    fetchCollectionFromFirebase('samyuktha_classes', []).then(data => {
      if (Array.isArray(data) && data.length > 0) setClasses(data);
    }).catch(() => {});
  }, []);

  useEffect(() => {
    const unsubscribe = onFirebaseUpdate((event) => {
      if (event.key === 'samyuktha_classes' && Array.isArray(event.data)) {
        setClasses(event.data);
      }
    });
    return unsubscribe;
  }, []);

  const handleOpenModal = (cls: any = null) => {
    if (cls) {
      setEditingId(cls.id);
      setNewClass({ 
        name: cls.name, 
        instructor: cls.instructor, 
        startTime: cls.startTime || cls.time?.split(' ').pop() || '08:00', 
        days: cls.days || [], 
        capacity: cls.capacity 
      });
    } else {
      setEditingId(null);
      setNewClass({ name: '', instructor: '', startTime: '08:00', days: [], capacity: 20 });
    }
    setIsModalOpen(true);
  };

  const handleDayToggle = (day: string) => {
    setNewClass(prev => ({
      ...prev,
      days: prev.days.includes(day) 
        ? prev.days.filter(d => d !== day)
        : [...prev.days, day]
    }));
  };

  const handleAddClass = (e: React.FormEvent) => {
    e.preventDefault();
    if (!newClass.name || !newClass.instructor || newClass.days.length === 0) return;

    if (editingId) {
      setClasses(classes.map(c => c.id === editingId ? { ...c, ...newClass } : c));
    } else {
      const classEntry = {
        id: Date.now(),
        ...newClass,
        enrolled: 0,
        status: 'Active'
      };
      setClasses([...classes, classEntry]);
    }
    setIsModalOpen(false);
  };

  const handleDeleteClass = async (id: number) => {
    const updated = classes.filter(c => c.id !== id);
    setClasses(updated);
    setLocalStorage('samyuktha_classes', updated);
    await deleteDocFromFirebase('samyuktha_classes', id);
  };

  return (
    <div className="page-container">
      <div className="page-header d-flex justify-between align-center">
        <div>
          <h1 className="page-title">Classes Schedule</h1>
          <p className="page-subtitle">Manage weekly recurring classes and instructors.</p>
        </div>
        <button className="btn-primary" onClick={() => handleOpenModal()}>
          <Plus size={18} /> Schedule New Class
        </button>
      </div>

      <div className="classes-grid grid-cards">
        {classes.map(cls => (
          <div key={cls.id} className="class-card glass-panel relative">
             <div className="card-top d-flex justify-between align-center border-bottom pb-2 mb-3">
               <div className="d-flex align-center gap-2">
                 <div className="icon-circle brand-bg">
                   <Activity size={18} color="white" />
                 </div>
                 <h3 style={{ margin: 0 }}>{cls.name}</h3>
               </div>
               <div className="d-flex gap-2">
                 <button className="icon-btn-small" onClick={() => handleOpenModal(cls)} title="Edit">
                   <Edit2 size={16} />
                 </button>
                 <button className="icon-btn-small" style={{ color: 'var(--danger)' }} onClick={() => handleDeleteClass(cls.id)}>
                   <Trash2 size={16} />
                 </button>
               </div>
             </div>
             
             <div className="class-details">
                <p><Clock size={14} className="text-muted" /> <strong>Time:</strong> {cls.startTime}</p>
                <div className="days-indicator mt-2 mb-3">
                   {DAYS_OF_WEEK.map(day => (
                     <span key={day} className={`day-pill ${cls.days?.includes(day) ? 'active' : ''}`}>
                       {day.charAt(0)}
                     </span>
                   ))}
                </div>
                <p><Users size={14} className="text-muted" /> <strong>Instructor:</strong> {cls.instructor}</p>
                <div className="capacity-bar mt-3">
                  <div className="d-flex justify-between text-sm mb-1 text-muted">
                    <span>Capacity: {cls.enrolled}/{cls.capacity}</span>
                    <span>{Math.round((cls.enrolled / (cls.capacity || 1)) * 100)}% Full</span>
                  </div>
                  <div className="progress-bg">
                    <div className="progress-fill" style={{ width: `${(cls.enrolled / (cls.capacity || 1)) * 100}%`}}></div>
                  </div>
                </div>
             </div>
          </div>
        ))}
        {classes.length === 0 && (
          <div style={{ padding: '2rem', color: 'var(--text-muted)', gridColumn: '1 / -1', textAlign: 'center' }}>No classes scheduled yet. Create one!</div>
        )}
      </div>

      {isModalOpen && (
        <div className="modal-overlay">
          <div className="modal-content">
            <div className="modal-header">
              <h2 className="modal-title">{editingId ? 'Edit Class' : 'Schedule New Class'}</h2>
              <button className="close-btn" onClick={() => setIsModalOpen(false)}>
                <X size={24} />
              </button>
            </div>
            <form onSubmit={handleAddClass}>
              <div className="form-group">
                <label>Class Name</label>
                <input 
                  type="text" 
                  className="input-field" 
                  value={newClass.name}
                  onChange={e => setNewClass({...newClass, name: e.target.value})}
                  required
                />
              </div>
              <div className="form-group">
                <label>Instructor</label>
                <input 
                  type="text" 
                  className="input-field" 
                  value={newClass.instructor}
                  onChange={e => setNewClass({...newClass, instructor: e.target.value})}
                  required
                />
              </div>
              
              <div className="form-group">
                <label>Days of Week</label>
                <div className="days-selector">
                  {DAYS_OF_WEEK.map(day => (
                    <button
                      key={day}
                      type="button"
                      className={`day-btn ${newClass.days.includes(day) ? 'selected' : ''}`}
                      onClick={() => handleDayToggle(day)}
                    >
                      {day}
                    </button>
                  ))}
                </div>
              </div>

              <div style={{display: 'flex', gap: '1rem'}}>
                <div className="form-group" style={{flex: 1}}>
                  <label>Start Time</label>
                  <input 
                    type="time" 
                    className="input-field" 
                    value={newClass.startTime}
                    onChange={e => setNewClass({...newClass, startTime: e.target.value})}
                    required
                  />
                </div>
                <div className="form-group" style={{flex: 1}}>
                  <label>Capacity</label>
                  <input 
                    type="number" 
                    className="input-field" 
                    value={newClass.capacity}
                    onChange={e => setNewClass({...newClass, capacity: parseInt(e.target.value) || 0})}
                    required
                  />
                </div>
              </div>
              
              <div className="modal-actions">
                <button type="button" className="btn-secondary" onClick={() => setIsModalOpen(false)}>Cancel</button>
                <button type="submit" className="btn-primary">Save Class</button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};

export default Classes;
