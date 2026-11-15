// Yoga Practice Milestone System
// Enhanced design system with dual progress paths and elemental symbolism

export type Element = 'earth' | 'water' | 'fire' | 'ether';
export type Chakra = 'muladhara' | 'svadhishthana' | 'manipura' | 'anahata' | 'vishuddha' | 'ajna' | 'sahasrara';

export interface SolidificationMilestone {
  sessions: number;
  name: string;
  chakra: Chakra;
  element: Element;
  description: string;
  colorGradient: string[];
  stage: 'foundation' | 'transformation' | 'mastery';
}

export interface IntensityAchievement {
  id: string;
  name: string;
  description: string;
  requirement: string;
  vibe: string;
  colorGradient: string[];
  element: Element;
}

export interface MilestoneProgress {
  currentSessions: number;
  currentSolidificationMilestone: SolidificationMilestone;
  nextSolidificationMilestone: SolidificationMilestone | null;
  unlockedAchievements: IntensityAchievement[];
  upcomingAchievements: IntensityAchievement[];
}

// Solidification Path: Journey from Earth to Ether
export const SOLIDIFICATION_PATH: SolidificationMilestone[] = [
  {
    sessions: 10,
    name: 'The Root Spark',
    chakra: 'muladhara',
    element: 'earth',
    description: 'Ignition of a solid, grounded beginning',
    colorGradient: ['#8B4513', '#A0522D', '#D2691E'],
    stage: 'foundation'
  },
  {
    sessions: 20,
    name: 'Steady Stone',
    chakra: 'muladhara',
    element: 'earth',
    description: 'Establishment of a reliable, physical structure and discipline',
    colorGradient: ['#654321', '#8B7355', '#A0522D'],
    stage: 'foundation'
  },
  {
    sessions: 30,
    name: 'Flowing Current',
    chakra: 'svadhishthana',
    element: 'water',
    description: 'Movement and breath become natural, intuitive, and fluid',
    colorGradient: ['#1E3A8A', '#3B82F6', '#60A5FA'],
    stage: 'foundation'
  },
  {
    sessions: 50,
    name: 'Rising Heat',
    chakra: 'manipura',
    element: 'fire',
    description: 'Practice generates transformative internal energy, reshaping the body',
    colorGradient: ['#DC2626', '#EA580C', '#F59E0B'],
    stage: 'transformation'
  },
  {
    sessions: 100,
    name: 'Solar Core',
    chakra: 'manipura',
    element: 'fire',
    description: 'Cultivation of a personal, radiant, and powerful energy source',
    colorGradient: ['#FBBF24', '#F59E0B', '#D97706'],
    stage: 'transformation'
  },
  {
    sessions: 200,
    name: 'Infinite Ether',
    chakra: 'sahasrara',
    element: 'ether',
    description: 'Yoga is seamlessly woven into the fabric of being, a boundless part of consciousness',
    colorGradient: ['#7C3AED', '#8B5CF6', '#A78BFA'],
    stage: 'mastery'
  }
];

// Intensity Arc: Achievements of Dedication
export const INTENSITY_ARC: IntensityAchievement[] = [
  {
    id: 'weekly_whirlwind',
    name: 'The Weekly Whirlwind',
    description: '5 Classes in 1 Week',
    requirement: '5 sessions in 7 days',
    vibe: 'A quick, energizing, and refreshing gust of air that clears stagnation',
    colorGradient: ['#0EA5E9', '#38BDF8', '#7DD3FC'],
    element: 'fire'
  },
  {
    id: 'lunar_surge',
    name: 'Lunar Surge',
    description: '12 Sessions in 20 Days',
    requirement: '12 sessions in 20 days',
    vibe: 'Tapping into the potent, cyclical intensity of a lunar phase with focused dedication',
    colorGradient: ['#6366F1', '#8B5CF6', '#A78BFA'],
    element: 'earth'
  },
  {
    id: 'tidal_force',
    name: 'Tidal Force',
    description: '17 Sessions in 1 Month',
    requirement: '17 sessions in 30 days',
    vibe: 'The powerful, unstoppable rhythm of commitment that reshapes personal boundaries',
    colorGradient: ['#1D4ED8', '#3B82F6', '#60A5FA'],
    element: 'water'
  },
  {
    id: 'seasonal_equinox',
    name: 'Seasonal Equinox',
    description: '45 Sessions in 3 Months',
    requirement: '45 sessions in 90 days',
    vibe: 'Achieving perfect balance and alignment, mirroring a seasonal shift in personal energy',
    colorGradient: ['#10B981', '#34D399', '#6EE7B7'],
    element: 'earth'
  },
  {
    id: 'solar_cycle',
    name: 'The Solar Cycle',
    description: '160 Sessions in 10 Months',
    requirement: '160 sessions in 300 days',
    vibe: 'The "Long Burn" of fire that has now become a permanent, radiant light',
    colorGradient: ['#F59E0B', '#FBBF24', '#FCD34D'],
    element: 'fire'
  }
];

// Color gradient system for different stages
export const STAGE_COLORS = {
  foundation: {
    name: 'Foundation',
    description: 'Physical Realm / Earth & Water',
    gradient: 'linear-gradient(135deg, #8B4513 0%, #A0522D 50%, #1E3A8A 100%)',
    colors: ['#8B4513', '#A0522D', '#1E3A8A']
  },
  transformation: {
    name: 'Transformation',
    description: 'Power & Energy / Fire',
    gradient: 'linear-gradient(135deg, #DC2626 0%, #EA580C 50%, #F59E0B 100%)',
    colors: ['#DC2626', '#EA580C', '#F59E0B']
  },
  mastery: {
    name: 'Mastery & Intensity',
    description: 'Spirit & Atmosphere / Air & Ether',
    gradient: 'linear-gradient(135deg, #7C3AED 0%, #8B5CF6 50%, #A78BFA 100%)',
    colors: ['#7C3AED', '#8B5CF6', '#A78BFA']
  }
};

// Helper functions
export function getCurrentSolidificationMilestone(sessions: number): SolidificationMilestone {
  const sorted = [...SOLIDIFICATION_PATH].sort((a, b) => b.sessions - a.sessions);
  return sorted.find(milestone => sessions >= milestone.sessions) || SOLIDIFICATION_PATH[0];
}

export function getNextSolidificationMilestone(sessions: number): SolidificationMilestone | null {
  const upcoming = SOLIDIFICATION_PATH
    .filter(milestone => milestone.sessions > sessions)
    .sort((a, b) => a.sessions - b.sessions);
  return upcoming[0] || null;
}

export function getProgressToNextMilestone(sessions: number): { current: number; next: number; percentage: number } {
  const current = getCurrentSolidificationMilestone(sessions);
  const next = getNextSolidificationMilestone(sessions);
  
  if (!next) {
    return { current: sessions, next: sessions, percentage: 100 };
  }
  
  const percentage = Math.min(100, ((sessions - current.sessions) / (next.sessions - current.sessions)) * 100);
  return { current: sessions, next: next.sessions, percentage };
}

export function getStageColorGradient(sessions: number): string {
  if (sessions >= 200) return STAGE_COLORS.mastery.gradient;
  if (sessions >= 50) return STAGE_COLORS.transformation.gradient;
  return STAGE_COLORS.foundation.gradient;
}

export function getElementIcon(element: Element): string {
  const icons: Record<Element, string> = {
    earth: '🌍',
    water: '💧',
    fire: '🔥',
    ether: '✨'
  };
  return icons[element];
}

export function getChakraIcon(chakra: Chakra): string {
  const icons: Record<Chakra, string> = {
    muladhara: '🟫',
    svadhishthana: '🟧',
    manipura: '🟨',
    anahata: '🟩',
    vishuddha: '🟦',
    ajna: '🟪',
    sahasrara: '🟣'
  };
  return icons[chakra];
}

export function getAchievementIcon(achievementId: string): string {
  const icons: Record<string, string> = {
    weekly_whirlwind: '🌀', // Whirlwind/cyclone
    lunar_surge: '🌙', // Moon
    tidal_force: '🌊', // Wave
    seasonal_equinox: '⚖️', // Balance scales
    solar_cycle: '☀️', // Sun for solar cycle
  };
  return icons[achievementId] || '🏆'; // Default trophy icon
}