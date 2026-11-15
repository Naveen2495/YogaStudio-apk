// Comprehensive initial seed data for Samyuktha Yoga App
// Used when localStorage is empty and Firestore is initializing, rate-limited, or in a fresh browser

export const DEFAULT_SETTINGS = {
  centerName: 'Samyuktha Yoga',
  email: 'contact@samyukthayoga.com',
  phone: '+91 98765 43210',
  website: 'www.samyuktha-yoga.com',
  logo: '/brand-logo.png',
  currency: 'INR'
};

export const DEFAULT_USERS = [
  { id: 'admin', email: 'admin@samyuktha.com', password: 'admin123', role: 'admin', name: 'Administrator' },
  { id: 'manager', email: 'manager@samyuktha.com', password: 'manager123', role: 'manager', name: 'Manager' }
];

export const DEFAULT_PACKAGES = [
  { id: 1, name: 'Monthly Standard', type: 'Monthly Package', duration: '1 Month', price: '3500', discountedPrice: '3000', description: 'Unlimited standard morning & evening yoga classes for 1 month.' },
  { id: 2, name: 'Quarterly Wellness', type: 'Quarterly Package', duration: '3 Months', price: '9500', discountedPrice: '8500', description: 'Full access to all classes + monthly posture assessment.' },
  { id: 3, name: 'Annual Premium', type: 'Annual Package', duration: '1 Year', price: '30000', discountedPrice: '27000', description: 'VIP all-inclusive year-round access with personal consultations.' },
  { id: 4, name: '10-Class Pass', type: 'Class Pack', duration: '10 Sessions', price: '4000', discountedPrice: '3600', description: 'Flexible 10 sessions pass valid for 60 days.' },
  { id: 5, name: 'Drop in session', type: 'Drop in session', duration: '1 Session', price: '500', discountedPrice: '', description: 'Single class pass for visitors and trial follow-ups.' }
];

export const DEFAULT_CLASSES = [
  { id: 1, name: 'Morning Hatha Yoga', instructor: 'Priya Sharma', startTime: '07:00', days: ['Mon', 'Wed', 'Fri'], capacity: 20, enrolled: 8, status: 'Active' },
  { id: 2, name: 'Vinyasa Flow', instructor: 'Rahul Verma', startTime: '08:30', days: ['Tue', 'Thu', 'Sat'], capacity: 18, enrolled: 12, status: 'Active' },
  { id: 3, name: 'Evening Power Yoga', instructor: 'Ananya Patel', startTime: '18:00', days: ['Mon', 'Wed', 'Fri'], capacity: 22, enrolled: 15, status: 'Active' },
  { id: 4, name: 'Pranayama & Meditation', instructor: 'Swami Shanti', startTime: '19:15', days: ['Tue', 'Thu'], capacity: 25, enrolled: 10, status: 'Active' },
  { id: 5, name: 'Weekend Gentle Restorative', instructor: 'Priya Sharma', startTime: '08:00', days: ['Sat', 'Sun'], capacity: 20, enrolled: 6, status: 'Active' }
];

export const DEFAULT_CLASS_SCHEDULES = [
  { id: '101-Monday', classType: 'Morning Hatha Yoga', coach: 'Priya Sharma', day: 'Monday', startTime: '07:00', endTime: '08:00' },
  { id: '101-Wednesday', classType: 'Morning Hatha Yoga', coach: 'Priya Sharma', day: 'Wednesday', startTime: '07:00', endTime: '08:00' },
  { id: '101-Friday', classType: 'Morning Hatha Yoga', coach: 'Priya Sharma', day: 'Friday', startTime: '07:00', endTime: '08:00' },
  { id: '102-Tuesday', classType: 'Vinyasa Flow', coach: 'Rahul Verma', day: 'Tuesday', startTime: '08:30', endTime: '09:30' },
  { id: '102-Thursday', classType: 'Vinyasa Flow', coach: 'Rahul Verma', day: 'Thursday', startTime: '08:30', endTime: '09:30' },
  { id: '102-Saturday', classType: 'Vinyasa Flow', coach: 'Rahul Verma', day: 'Saturday', startTime: '08:30', endTime: '09:30' },
  { id: '103-Monday', classType: 'Evening Power Yoga', coach: 'Ananya Patel', day: 'Monday', startTime: '18:00', endTime: '19:00' },
  { id: '103-Wednesday', classType: 'Evening Power Yoga', coach: 'Ananya Patel', day: 'Wednesday', startTime: '18:00', endTime: '19:00' },
  { id: '103-Friday', classType: 'Evening Power Yoga', coach: 'Ananya Patel', day: 'Friday', startTime: '18:00', endTime: '19:00' },
  { id: '104-Sunday', classType: 'Weekend Gentle Restorative', coach: 'Priya Sharma', day: 'Sunday', startTime: '08:00', endTime: '09:00' }
];

export const DEFAULT_MEMBERS = [
  {
    id: 1,
    name: 'Sarah Jenkins',
    mobile: '9876543211',
    gender: 'Female',
    age: '29',
    plan: 'Annual Premium',
    status: 'Active',
    expires: '2027-01-15',
    healthIssues: 'Mild lower back stiffness',
    joinDate: '2026-01-15'
  },
  {
    id: 2,
    name: 'Michael Chen',
    mobile: '9876543212',
    gender: 'Male',
    age: '34',
    plan: 'Monthly Standard',
    status: 'Active',
    expires: '2026-10-20',
    healthIssues: 'None',
    joinDate: '2026-08-20'
  },
  {
    id: 3,
    name: 'Priya Sharma',
    mobile: '9876543213',
    gender: 'Female',
    age: '31',
    plan: '10-Class Pass',
    status: 'Active',
    expires: '2026-11-05',
    healthIssues: 'Neck tension from desk work',
    joinDate: '2026-09-01'
  }
];

import { ZOHO_LEADS } from '../data/zohoLeads';

export const DEFAULT_LEADS = ZOHO_LEADS;

export function getSeedData(key: string): unknown {
  switch (key) {
    case 'samyuktha_settings':
      return DEFAULT_SETTINGS;
    case 'samyuktha_users':
      return DEFAULT_USERS;
    case 'samyuktha_packages':
      return DEFAULT_PACKAGES;
    case 'samyuktha_classes':
      return DEFAULT_CLASSES;
    case 'samyuktha_classes_schedule':
      return DEFAULT_CLASS_SCHEDULES;
    case 'samyuktha_members':
      return DEFAULT_MEMBERS;
    case 'samyuktha_leads':
      return DEFAULT_LEADS;
    case 'samyuktha_attendance':
      return [];
    default:
      return null;
  }
}
