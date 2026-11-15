// Helper functions for class scheduling

import { getLocalStorage, setLocalStorage } from './storageSync';

export type ClassSchedule = {
  id: string;
  classType: string;
  coach: string;
  day: string;
  startTime: string;
  endTime: string;
};

// Get upcoming classes for the next 7 days
export const getUpcomingClasses = (): ClassSchedule[] => {
  try {
    const storedClasses = getLocalStorage<ClassSchedule[]>('samyuktha_classes_schedule', []);
    if (!storedClasses || storedClasses.length === 0) return [];
    
    const allClasses: ClassSchedule[] = storedClasses;
    const today = new Date();
    
    return allClasses.filter(cls => {
      const days = ['Sunday', 'Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday'];
      const classDayIndex = days.indexOf(cls.day);
      const todayIndex = today.getDay();
      
      // Calculate days until class (0-6)
      let daysUntil = classDayIndex - todayIndex;
      if (daysUntil < 0) daysUntil += 7;
      
      return daysUntil <= 7; // Show classes for next 7 days
    });
  } catch (e) {
    console.error('Error reading class schedule:', e);
    return [];
  }
};

// Save class schedule to localStorage with Firebase sync
export const saveClassSchedule = (schedule: ClassSchedule[]) => {
  try {
    setLocalStorage('samyuktha_classes_schedule', schedule);
  } catch (e) {
    console.error('Error saving class schedule:', e);
  }
};