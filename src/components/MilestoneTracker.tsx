import React from 'react';
import './MilestoneTracker.css';
import {
  SOLIDIFICATION_PATH,
  INTENSITY_ARC,
  getCurrentSolidificationMilestone,
  getNextSolidificationMilestone,
  getProgressToNextMilestone,
  getStageColorGradient,
  getElementIcon,
  getChakraIcon,
  getAchievementIcon
} from '../lib/milestoneSystem';

interface MilestoneTrackerProps {
  totalClasses: number;
  currentStreak: number;
  attendanceRate: number;
  unlockedBadges: string[];
}

const MilestoneTracker: React.FC<MilestoneTrackerProps> = ({
  totalClasses,
  currentStreak,
  attendanceRate,
  unlockedBadges
}) => {
  const currentMilestone = getCurrentSolidificationMilestone(totalClasses);
  const nextMilestone = getNextSolidificationMilestone(totalClasses);
  const progress = getProgressToNextMilestone(totalClasses);
  const stageGradient = getStageColorGradient(totalClasses);

  // Use the unlockedBadges prop to determine which achievements are unlocked
  // Convert badge IDs to achievement objects
  const unlockedAchievements = INTENSITY_ARC.filter(achievement =>
    unlockedBadges.includes(achievement.id)
  );

  return (
    <div className="milestone-tracker premium-design">
      {/* Premium Header */}
      <div className="premium-header">
        <h3>Progression & Achievements</h3>
        <div className="premium-streak-counter">
          <span>🔥</span>
          <span>{currentStreak} day streak • {totalClasses} sessions • {attendanceRate}% attendance</span>
        </div>
      </div>

      {/* Current Stage - Premium Card */}
      <div className="premium-stage-card" style={{ background: stageGradient }}>
        <div className="premium-stage-content">
          <div className="premium-stage-icon">
            {getElementIcon(currentMilestone.element)}
          </div>
          <div className="premium-stage-info">
            <h4>Current Stage</h4>
            <h2>{currentMilestone.name}</h2>
            <p>{currentMilestone.description}</p>
            <div className="premium-stage-tags">
              <span className="premium-stage-tag">
                {getChakraIcon(currentMilestone.chakra)} {currentMilestone.chakra}
              </span>
              <span className="premium-stage-tag">
                {getElementIcon(currentMilestone.element)} {currentMilestone.element}
              </span>
              <span className="premium-stage-tag">
                {currentMilestone.sessions} sessions
              </span>
            </div>
          </div>
        </div>
      </div>

      {/* Dual Paths Container */}
      <div className="premium-paths-container">
        {/* The Journey Inward */}
        <div className="premium-path-section journey-inward">
          <div className="premium-path-title">
            <span className="premium-path-icon">🌱</span>
            <h4>The Journey Inward</h4>
            <span className="premium-path-subtitle">Honor the slow, sacred progression of your consistent practice.</span>
          </div>
          
          <div className="premium-progress-container">
            <div className="premium-progress-bar">
              <div
                className="premium-progress-fill"
                style={{
                  width: `${progress.percentage}%`,
                  background: stageGradient
                }}
              ></div>
            </div>
            <div className="premium-progress-labels">
              <span>{totalClasses} sessions</span>
              <span>{nextMilestone ? `${nextMilestone.sessions} sessions` : 'Max Level'}</span>
            </div>
          </div>

          <div className="premium-milestones-grid">
            {SOLIDIFICATION_PATH.map((milestone) => {
              const isCurrent = milestone.sessions === currentMilestone.sessions;
              const isUnlocked = totalClasses >= milestone.sessions;
              const isUpcoming = milestone.sessions > totalClasses;
              
              return (
                <div
                  key={milestone.sessions}
                  className={`premium-milestone-card ${isCurrent ? 'current' : ''} ${isUnlocked ? 'unlocked' : 'locked'}`}
                  style={{
                    borderColor: isCurrent ? milestone.colorGradient[1] : 'transparent',
                    background: isUnlocked
                      ? `linear-gradient(135deg, ${milestone.colorGradient[0]}15, ${milestone.colorGradient[2]}15)`
                      : 'rgba(248, 249, 250, 0.8)',
                    backdropFilter: 'blur(10px)'
                  }}
                >
                  <div className="premium-milestone-header">
                    <div className="premium-milestone-icon">
                      {getElementIcon(milestone.element)}
                    </div>
                    <div className="premium-milestone-session-count">
                      {milestone.sessions}
                    </div>
                  </div>
                  <div className="premium-milestone-content">
                    <h5>{milestone.name}</h5>
                    <p className="premium-milestone-description">{milestone.description}</p>
                    <div className="premium-milestone-meta">
                      <span className="premium-milestone-element">{milestone.element}</span>
                      <span className="premium-milestone-stage">{milestone.stage}</span>
                    </div>
                    <div className="premium-milestone-status">
                      {isCurrent && <span className="premium-status-current">Current</span>}
                      {isUnlocked && !isCurrent && <span className="premium-status-unlocked">✓ Achieved</span>}
                      {isUpcoming && <span className="premium-status-upcoming">{milestone.sessions - totalClasses} to go</span>}
                    </div>
                  </div>
                </div>
              );
            })}
          </div>
        </div>

        {/* Intensity Arc */}
        <div className="premium-path-section intensity-arc">
          <div className="premium-path-title">
            <span className="premium-path-icon">⚡</span>
            <h4>The Intensity Arc</h4>
            <span className="premium-path-subtitle">Milestones born from focused periods of unwavering commitment.</span>
          </div>

          <div className="premium-achievements-grid">
            {INTENSITY_ARC.map((achievement) => {
              const isUnlocked = unlockedAchievements.some(a => a.id === achievement.id);
              
              return (
                <div
                  key={achievement.id}
                  className={`premium-achievement-card ${isUnlocked ? 'unlocked' : 'locked'}`}
                  style={{
                    background: isUnlocked
                      ? `linear-gradient(135deg, ${achievement.colorGradient[0]}15, ${achievement.colorGradient[2]}15)`
                      : 'rgba(248, 249, 250, 0.8)',
                    borderLeft: `4px solid ${isUnlocked ? achievement.colorGradient[1] : '#d1d5db'}`,
                    backdropFilter: 'blur(10px)'
                  }}
                >
                  <div className="premium-achievement-header">
                    <div className="premium-achievement-icon">
                      {getAchievementIcon(achievement.id)}
                    </div>
                    <div className="premium-achievement-status">
                      {isUnlocked ? <span>🌟</span> : <span>🔒</span>}
                    </div>
                  </div>
                  <div className="premium-achievement-content">
                    <h5>{achievement.name}</h5>
                    <p className="premium-achievement-description">{achievement.description}</p>
                    <div className="premium-achievement-requirement">
                      <span>Requirement:</span> {achievement.requirement}
                    </div>
                    <div className="premium-achievement-vibe">
                      <em>"{achievement.vibe}"</em>
                    </div>
                    <div className="premium-achievement-meta">
                      <span className="premium-achievement-element-tag">
                        {getElementIcon(achievement.element)} {achievement.element}
                      </span>
                    </div>
                  </div>
                </div>
              );
            })}
          </div>
        </div>
      </div>

      {/* Premium Legend */}
      <div className="premium-legend-container">
        <h5>Energetic Evolution</h5>
        <div className="premium-legend-items">
          <div className="premium-legend-item">
            <div className="premium-legend-color" style={{ background: 'linear-gradient(135deg, #8B4513, #A0522D, #1E3A8A)' }}></div>
            <span>Foundation (Earth & Water)</span>
          </div>
          <div className="premium-legend-item">
            <div className="premium-legend-color" style={{ background: 'linear-gradient(135deg, #DC2626, #EA580C, #F59E0B)' }}></div>
            <span>Transformation (Fire)</span>
          </div>
          <div className="premium-legend-item">
            <div className="premium-legend-color" style={{ background: 'linear-gradient(135deg, #7C3AED, #8B5CF6, #A78BFA)' }}></div>
            <span>Mastery (Air & Ether)</span>
          </div>
        </div>
      </div>
    </div>
  );
};

export default MilestoneTracker;