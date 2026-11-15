import React, { useState, useEffect } from 'react';
import './ClassScheduling.css';
import { saveClassSchedule } from '../lib/classUtils';
import { getLocalStorage, onFirebaseUpdate, fetchCollectionFromFirebase, deleteDocFromFirebase } from '../lib/storageSync';

const ClassScheduling: React.FC = () => {
  const [schedule, setSchedule] = useState<any[]>(() => {
    try {
      const stored = getLocalStorage<any[]>('samyuktha_classes_schedule', []);
      return Array.isArray(stored) ? stored : [];
    } catch {
      return [];
    }
  });
  const [newClass, setNewClass] = useState({
    classType: '',
    coach: '',
    days: [] as string[],
    startTime: '07:00',
    endTime: '08:00'
  });

  useEffect(() => {
    fetchCollectionFromFirebase('samyuktha_classes_schedule', []).then(data => {
      if (Array.isArray(data) && data.length > 0) setSchedule(data);
    }).catch(() => {});
  }, []);

  useEffect(() => {
    const unsubscribe = onFirebaseUpdate((event) => {
      if (event.key === 'samyuktha_classes_schedule' && Array.isArray(event.data)) {
        setSchedule(event.data);
      }
    });
    return unsubscribe;
  }, []);

  const daysOfWeek = ['Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday', 'Sunday'];

  const handleInputChange = (e: React.ChangeEvent<HTMLInputElement | HTMLSelectElement>) => {
    const { name, value } = e.target;
    setNewClass(prev => ({
      ...prev,
      [name]: value
    }));
  };

  const handleDayChange = (day: string) => {
    setNewClass(prev => {
      const newDays = prev.days.includes(day)
        ? prev.days.filter(d => d !== day)
        : [...prev.days, day];
      
      return {
        ...prev,
        days: newDays
      };
    });
  };

  const addClass = () => {
    if (newClass.classType && newClass.coach && newClass.days.length > 0) {
      // Create classes for each selected day with valid integer BIGINT IDs
      const newClasses = newClass.days.map((day, idx) => ({
        id: Date.now() + idx + Math.floor(Math.random() * 1000),
        classType: newClass.classType,
        coach: newClass.coach,
        day,
        startTime: newClass.startTime,
        endTime: newClass.endTime
      }));
      
      const updatedSchedule = [...schedule, ...newClasses];
      setSchedule(updatedSchedule);
      saveClassSchedule(updatedSchedule);
      
      // Reset form
      setNewClass({
        classType: '',
        coach: '',
        days: [],
        startTime: '07:00',
        endTime: '08:00'
      });
    }
  };

  const removeClass = async (id: string | number) => {
    const updatedSchedule = schedule.filter(cls => String(cls.id) !== String(id));
    setSchedule(updatedSchedule);
    saveClassSchedule(updatedSchedule);
    await deleteDocFromFirebase('samyuktha_classes_schedule', id);
  };

  // Automatically update end time when start time changes
  const updateEndTime = (startTime: string) => {
    const [hours, minutes] = startTime.split(':').map(Number);
    let endHour = hours + 1;
    if (endHour >= 24) endHour = 0; // Handle midnight wrap-around
    
    const endTime = `${endHour.toString().padStart(2, '0')}:${minutes.toString().padStart(2, '0')}`;
    setNewClass(prev => ({
      ...prev,
      startTime,
      endTime
    }));
  };

  return (
    <div className="page-container">
      <div className="glass-panel">
        <h1>Create and manage your weekly class schedule</h1>
        
        <div className="scheduling-form">
          <div className="form-row">
            <div className="form-group">
              <label>Class Type</label>
              <input 
                type="text" 
                name="classType" 
                value={newClass.classType} 
                onChange={handleInputChange} 
                placeholder="Vinyasa Yoga"
              />
            </div>
            
            <div className="form-group">
              <label>Coach</label>
              <input 
                type="text" 
                name="coach" 
                value={newClass.coach} 
                onChange={handleInputChange} 
                placeholder="Coach Name"
              />
            </div>
          </div>
          
          <div className="form-row">
            <div className="form-group">
              <label>Days</label>
              <div className="days-selector">
                {daysOfWeek.map(day => (
                  <label key={day} className="day-checkbox">
                    <input
                      type="checkbox"
                      checked={newClass.days.includes(day)}
                      onChange={() => handleDayChange(day)}
                    />
                    {day.substring(0, 3)}
                  </label>
                ))}
              </div>
            </div>
          </div>
          
          <div className="form-row">
            <div className="form-group">
              <label>Start Time</label>
              <input 
                type="time" 
                name="startTime" 
                value={newClass.startTime} 
                onChange={(e) => {
                  handleInputChange(e);
                  updateEndTime(e.target.value);
                }}
              />
            </div>
            
            <div className="form-group">
              <label>End Time</label>
              <div className="time-display">{newClass.endTime}</div>
            </div>
          </div>
          
          <button className="btn-primary" onClick={addClass}>Add Class</button>
        </div>
        
        <div className="schedule-grid-wrapper">
          <div className="schedule-grid">
            <div className="schedule-header">
              <div className="time-cell">Time</div>
              {daysOfWeek.map(day => (
                <div key={day} className="day-cell">{day}</div>
              ))}
            </div>
            
            <div className="schedule-body">
              {Array.from({ length: 14 }, (_, i) => {
                const hour = 7 + i;
                const timeLabel = `${hour}:00`;
                
                return (
                  <div key={hour} className="schedule-row">
                    <div className="time-cell">{timeLabel}</div>
                    {daysOfWeek.map(day => {
                      const classInSlot = schedule.find(cls => 
                        cls.day === day && 
                        parseInt(cls.startTime.split(':')[0]) <= hour &&
                        parseInt(cls.endTime.split(':')[0]) > hour
                      );
                      
                      return (
                        <div key={`${day}-${hour}`} className="day-cell">
                          {classInSlot && (
                            <div className="class-slot">
                              <div className="class-name">{classInSlot.classType}</div>
                              <div className="class-details">
                                {classInSlot.coach}
                              </div>
                              <button 
                                className="remove-btn" 
                                onClick={() => removeClass(classInSlot.id)}
                              >
                                Remove
                              </button>
                            </div>
                          )}
                        </div>
                      );
                    })}
                  </div>
                );
              })}
            </div>
          </div>
        </div>
      </div>
    </div>
  );
};

export default ClassScheduling;