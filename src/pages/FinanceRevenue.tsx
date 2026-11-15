import React, { useState, useMemo } from 'react';
import {
  IndianRupee,
  TrendingUp,
  Users,
  BarChart3,
  PieChart as PieChartIcon,
  Wallet,
  ArrowUpRight,
} from 'lucide-react';
import './FinanceRevenue.css';

type TabKey = 'weekly' | 'monthly' | 'quarterly' | 'yearly';

interface MemberData {
  id: number;
  name: string;
  plan: string;
  startDate: string;
  status: string;
  expires: string;
}

interface PackageData {
  id: number;
  name: string;
  price: string;
  discountedPrice?: string;
  type: string;
  duration: string;
}

const PIE_COLORS = [
  '#10b981', '#3b82f6', '#8b5cf6', '#f59e0b',
  '#ef4444', '#ec4899', '#06b6d4', '#84cc16',
];

const FinanceRevenue: React.FC = () => {
  const [activeTab, setActiveTab] = useState<TabKey>('monthly');

  const [members, setMembers] = useState<MemberData[]>(() => {
    try {
      const saved = localStorage.getItem('samyuktha_members');
      const parsed = saved ? JSON.parse(saved) : [];
      return Array.isArray(parsed) ? parsed : [];
    } catch {
      return [];
    }
  });

  const [packages, setPackages] = useState<PackageData[]>(() => {
    try {
      const saved = localStorage.getItem('samyuktha_packages');
      const parsed = saved ? JSON.parse(saved) : [];
      return Array.isArray(parsed) ? parsed : [];
    } catch {
      return [];
    }
  });

  React.useEffect(() => {
    const syncData = () => {
      try {
        const savedMembers = localStorage.getItem('samyuktha_members');
        if (savedMembers) {
          const parsed = JSON.parse(savedMembers);
          setMembers(Array.isArray(parsed) ? parsed : []);
        }
      } catch (e) {
        console.error(e);
      }
      
      try {
        const savedPackages = localStorage.getItem('samyuktha_packages');
        if (savedPackages) {
          const parsed = JSON.parse(savedPackages);
          setPackages(Array.isArray(parsed) ? parsed : []);
        }
      } catch (e) {
        console.error(e);
      }
    };

    window.addEventListener('storage', syncData);
    window.addEventListener('supabase-storage-update', syncData);
    window.addEventListener('firebase-storage-update', syncData);
    syncData(); // Initial load
    return () => {
      window.removeEventListener('storage', syncData);
      window.removeEventListener('supabase-storage-update', syncData);
      window.removeEventListener('firebase-storage-update', syncData);
    };
  }, []);

  const packagePriceMap = useMemo(() => {
    const map: Record<string, number> = {};
    packages.forEach(p => { 
      // Prioritize discountedPrice for revenue calculation if available
      const price = p.discountedPrice && p.discountedPrice !== "" 
        ? parseFloat(p.discountedPrice) 
        : parseFloat(p.price);
      map[p.name] = price || 0; 
    });
    return map;
  }, [packages]);

  // Calculate revenue per member based on their plan
  const revenueData = useMemo(() => {
    const revenueByPlan: Record<string, number> = {};
    const revenueByDate: Record<string, number> = {};
    let totalRevenue = 0;
    let activeCount = 0;

    (Array.isArray(members) ? members : []).forEach(m => {
      if (!m) return;
      const price = packagePriceMap[m.plan] || 0;
      totalRevenue += price;

      // Revenue by plan
      if (!revenueByPlan[m.plan]) revenueByPlan[m.plan] = 0;
      revenueByPlan[m.plan] += price;

      // Revenue by date (startDate)
      if (m.startDate) {
        if (!revenueByDate[m.startDate]) revenueByDate[m.startDate] = 0;
        revenueByDate[m.startDate] += price;
      }

      if (m.status === 'Active') activeCount++;
    });

    return { revenueByPlan, revenueByDate, totalRevenue, activeCount };
  }, [members, packagePriceMap]);

  // Generate bar chart data based on active tab
  const barChartData = useMemo(() => {
    const now = new Date();
    const labels: string[] = [];
    const values: number[] = [];

    if (activeTab === 'weekly') {
      // Last 7 days
      for (let i = 6; i >= 0; i--) {
        const d = new Date(now);
        d.setDate(d.getDate() - i);
        const key = d.toISOString().split('T')[0];
        const dayLabel = d.toLocaleDateString('en-IN', { weekday: 'short' });
        labels.push(dayLabel);
        values.push(revenueData.revenueByDate[key] || 0);
      }
    } else if (activeTab === 'monthly') {
      // Last 4 weeks
      for (let w = 3; w >= 0; w--) {
        const weekEnd = new Date(now);
        weekEnd.setDate(weekEnd.getDate() - w * 7);
        const weekStart = new Date(weekEnd);
        weekStart.setDate(weekStart.getDate() - 6);

        let sum = 0;
        Object.entries(revenueData.revenueByDate).forEach(([date, val]) => {
          const d = new Date(date);
          if (d >= weekStart && d <= weekEnd) sum += val;
        });
        labels.push(`Wk ${4 - w}`);
        values.push(sum);
      }
    } else if (activeTab === 'quarterly') {
      // Last 3 months
      for (let i = 2; i >= 0; i--) {
        const monthDate = new Date(now.getFullYear(), now.getMonth() - i, 1);
        const monthName = monthDate.toLocaleDateString('en-IN', { month: 'short' });
        let sum = 0;
        Object.entries(revenueData.revenueByDate).forEach(([date, val]) => {
          const d = new Date(date);
          if (d.getMonth() === monthDate.getMonth() && d.getFullYear() === monthDate.getFullYear()) {
            sum += val;
          }
        });
        labels.push(monthName);
        values.push(sum);
      }
    } else {
      // Yearly — last 12 months
      for (let i = 11; i >= 0; i--) {
        const monthDate = new Date(now.getFullYear(), now.getMonth() - i, 1);
        const monthName = monthDate.toLocaleDateString('en-IN', { month: 'short' });
        let sum = 0;
        Object.entries(revenueData.revenueByDate).forEach(([date, val]) => {
          const d = new Date(date);
          if (d.getMonth() === monthDate.getMonth() && d.getFullYear() === monthDate.getFullYear()) {
            sum += val;
          }
        });
        labels.push(monthName);
        values.push(sum);
      }
    }

    return { labels, values };
  }, [activeTab, revenueData]);

  // Pie chart data
  const pieData = useMemo(() => {
    const entries = Object.entries(revenueData.revenueByPlan)
      .filter(([, v]) => v > 0)
      .sort((a, b) => b[1] - a[1]);
    const total = entries.reduce((s, [, v]) => s + v, 0);
    return entries.map(([name, value], i) => ({
      name,
      value,
      percentage: total > 0 ? ((value / total) * 100) : 0,
      color: PIE_COLORS[i % PIE_COLORS.length],
    }));
  }, [revenueData]);

  // Average revenue per month (based on unique months with data)
  const avgRevenue = useMemo(() => {
    const months = new Set<string>();
    Object.keys(revenueData.revenueByDate).forEach(date => {
      months.add(date.substring(0, 7)); // YYYY-MM
    });
    return months.size > 0 ? Math.round(revenueData.totalRevenue / months.size) : 0;
  }, [revenueData]);

  const formatCurrency = (val: number) => {
    if (val >= 100000) return `₹${(val / 100000).toFixed(1)}L`;
    if (val >= 1000) return `₹${(val / 1000).toFixed(1)}K`;
    return `₹${val.toLocaleString('en-IN')}`;
  };

  // Bar chart rendering
  const renderBarChart = () => {
    const { labels, values } = barChartData;
    const maxVal = Math.max(...values, 1);
    const chartWidth = 100; // percentage
    const chartHeight = 220;
    const bottomPadding = 40;
    const topPadding = 20;
    const leftPadding = 50;
    const rightPadding = 10;
    const drawableHeight = chartHeight - topPadding - bottomPadding;
    const barCount = labels.length;
    const totalBarArea = chartWidth - leftPadding - rightPadding;

    // Grid lines
    const gridLines = 4;
    const gridLineElements = [];
    for (let i = 0; i <= gridLines; i++) {
      const y = topPadding + (drawableHeight / gridLines) * i;
      const gridVal = Math.round(maxVal - (maxVal / gridLines) * i);
      gridLineElements.push(
        <g key={`grid-${i}`}>
          <line
            x1={leftPadding}
            y1={y}
            x2={chartWidth * 5.6}
            y2={y}
            className="bar-chart-gridline"
          />
          <text
            x={leftPadding - 8}
            y={y + 4}
            textAnchor="end"
            className="bar-chart-axis-label"
          >
            {formatCurrency(gridVal)}
          </text>
        </g>
      );
    }

    const barWidth = Math.min(36, (totalBarArea * 5.6) / barCount - 12);
    const gap = ((totalBarArea * 5.6) - barWidth * barCount) / (barCount + 1);

    return (
      <svg className="bar-chart-svg" viewBox={`0 0 ${chartWidth * 5.6} ${chartHeight}`} preserveAspectRatio="xMidYMid meet">
        <defs>
          <linearGradient id="barGrad" x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" stopColor="#10b981" stopOpacity="1" />
            <stop offset="100%" stopColor="#3b82f6" stopOpacity="0.8" />
          </linearGradient>
          <linearGradient id="barGradHover" x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" stopColor="#34d399" stopOpacity="1" />
            <stop offset="100%" stopColor="#60a5fa" stopOpacity="0.9" />
          </linearGradient>
        </defs>

        {gridLineElements}

        {labels.map((label, i) => {
          const barHeight = maxVal > 0 ? (values[i] / maxVal) * drawableHeight : 0;
          const x = leftPadding + gap + i * (barWidth + gap);
          const y = topPadding + drawableHeight - barHeight;

          return (
            <g key={i}>
              <rect
                className="bar-chart-bar bar-animate"
                x={x}
                y={y}
                width={barWidth}
                height={Math.max(barHeight, 0)}
                rx={4}
                ry={4}
                fill="url(#barGrad)"
                style={{ animationDelay: `${i * 0.08}s` }}
              />
              {values[i] > 0 && (
                <text
                  x={x + barWidth / 2}
                  y={y - 6}
                  textAnchor="middle"
                  className="bar-chart-value"
                >
                  {formatCurrency(values[i])}
                </text>
              )}
              <text
                x={x + barWidth / 2}
                y={chartHeight - bottomPadding + 18}
                textAnchor="middle"
                className="bar-chart-label"
              >
                {label}
              </text>
            </g>
          );
        })}
      </svg>
    );
  };

  // Pie chart rendering
  const renderPieChart = () => {
    if (pieData.length === 0) {
      return (
        <div className="finance-empty">
          <PieChartIcon size={40} />
          <p>No plan revenue data yet</p>
        </div>
      );
    }

    const cx = 100, cy = 100, r = 85;
    let cumulativeAngle = -90; // Start from top

    const slices = pieData.map((d, i) => {
      const angle = (d.percentage / 100) * 360;
      const startAngle = cumulativeAngle;
      const endAngle = cumulativeAngle + angle;
      cumulativeAngle = endAngle;

      const startRad = (startAngle * Math.PI) / 180;
      const endRad = (endAngle * Math.PI) / 180;
      const x1 = cx + r * Math.cos(startRad);
      const y1 = cy + r * Math.sin(startRad);
      const x2 = cx + r * Math.cos(endRad);
      const y2 = cy + r * Math.sin(endRad);
      const largeArc = angle > 180 ? 1 : 0;

      const pathData = pieData.length === 1
        ? `M ${cx},${cy - r} A ${r},${r} 0 1 1 ${cx - 0.001},${cy - r} Z`
        : `M ${cx},${cy} L ${x1},${y1} A ${r},${r} 0 ${largeArc} 1 ${x2},${y2} Z`;

      return (
        <path
          key={i}
          d={pathData}
          fill={d.color}
          className="pie-chart-slice"
        />
      );
    });

    return (
      <div className="pie-chart-container">
        <svg className="pie-chart-svg" viewBox="0 0 200 200">
          {slices}
          {/* Center hole for donut effect */}
          <circle cx={cx} cy={cy} r={45} fill="var(--bg-primary)" />
          <text
            x={cx}
            y={cy - 6}
            textAnchor="middle"
            fill="var(--text-primary)"
            fontSize="18"
            fontWeight="700"
            fontFamily="Outfit"
            style={{ fontSize: '18px' }}
          >
            {formatCurrency(revenueData.totalRevenue)}
          </text>
          <text
            x={cx}
            y={cy + 12}
            textAnchor="middle"
            fill="var(--text-muted)"
            fontSize="11"
            fontFamily="Outfit"
            fontWeight="bold"
            style={{ fontSize: '11px', fontWeight: 'bold' }}
          >
            Total Revenue
          </text>
        </svg>

        <div className="pie-legend">
          {pieData.map((d, i) => (
            <div key={i} className="pie-legend-item">
              <div className="pie-legend-dot" style={{ background: d.color }} />
              <span className="pie-legend-label" style={{ fontSize: '14px' }}>{d.name}</span>
              <span className="pie-legend-value" style={{ fontSize: '18px' }}>{formatCurrency(d.value)}</span>
              <span className="pie-legend-pct" style={{ fontSize: '15px' }}>{d.percentage.toFixed(1)}%</span>
            </div>
          ))}
        </div>
      </div>
    );
  };

  const tabs: { key: TabKey; label: string }[] = [
    { key: 'weekly', label: 'Weekly' },
    { key: 'monthly', label: 'Monthly' },
    { key: 'quarterly', label: 'Quarterly' },
    { key: 'yearly', label: 'Yearly' },
  ];

  const tabTotalRevenue = barChartData.values.reduce((a, b) => a + b, 0);

  return (
    <div className="finance-section">
      <div className="finance-section-header">
        <div className="header-icon">
          <Wallet size={22} />
        </div>
        <h2>Finance & Revenue</h2>
      </div>

      {/* Summary Cards */}
      <div className="finance-summary-cards">
        <div className="finance-summary-card glass-panel revenue">
          <div className="finance-card-icon" style={{ background: 'rgba(16, 185, 129, 0.15)', color: '#10b981' }}>
            <IndianRupee size={20} />
          </div>
          <div className="finance-card-value">{formatCurrency(revenueData.totalRevenue)}</div>
          <div className="finance-card-label">Total Revenue</div>
          {revenueData.totalRevenue > 0 && (
            <div className="finance-card-trend positive">
              <ArrowUpRight size={14} />
              <span>Lifetime</span>
            </div>
          )}
        </div>

        <div className="finance-summary-card glass-panel average">
          <div className="finance-card-icon" style={{ background: 'rgba(139, 92, 246, 0.15)', color: '#8b5cf6' }}>
            <TrendingUp size={20} />
          </div>
          <div className="finance-card-value">{formatCurrency(avgRevenue)}</div>
          <div className="finance-card-label">Avg Revenue / Month</div>
        </div>

        <div className="finance-summary-card glass-panel subscriptions">
          <div className="finance-card-icon" style={{ background: 'rgba(245, 158, 11, 0.15)', color: '#f59e0b' }}>
            <Users size={20} />
          </div>
          <div className="finance-card-value">{revenueData.activeCount}</div>
          <div className="finance-card-label">Active Subscriptions</div>
        </div>

        <div className="finance-summary-card glass-panel growth">
          <div className="finance-card-icon" style={{ background: 'rgba(6, 182, 212, 0.15)', color: '#06b6d4' }}>
            <BarChart3 size={20} />
          </div>
          <div className="finance-card-value">{members.length}</div>
          <div className="finance-card-label">Total Members Enrolled</div>
        </div>
      </div>

      {/* Tab Switcher */}
      <div
        className="finance-tabs"
        style={{
          width: '360px',
          textAlign: 'center',
          maxWidth: '100%',
          overflowX: 'auto',
          flexWrap: 'nowrap'
        }}
      >
        {tabs.map(t => (
          <button
            key={t.key}
            className={`finance-tab ${activeTab === t.key ? 'active' : ''}`}
            onClick={() => setActiveTab(t.key)}
            style={{
              paddingLeft: '16px',
              paddingRight: '16px',
              paddingTop: '0px',
              paddingBottom: '0px',
              height: '30px',
              fontSize: '12px',
              minWidth: 'unset',
              whiteSpace: 'nowrap',
              flexShrink: 0,
              display: 'inline-flex',
              alignItems: 'center',
              justifyContent: 'center'
            }}
          >
            {t.label}
          </button>
        ))}
      </div>

      {/* Charts */}
      <div className="finance-charts">
        <div className="chart-panel glass-panel">
          <div className="chart-panel-header">
            <h3>
              <BarChart3 size={18} style={{ marginRight: '0.5rem', verticalAlign: 'middle', opacity: 0.7 }} />
              Revenue Overview
            </h3>
            <span className="chart-total">{formatCurrency(tabTotalRevenue)}</span>
          </div>
          <div className="bar-chart-container">
            {tabTotalRevenue > 0 ? renderBarChart() : (
              <div className="finance-empty">
                <BarChart3 size={40} />
                <p>No revenue data for this period</p>
              </div>
            )}
          </div>
        </div>

        <div className="chart-panel glass-panel">
          <div
            className="chart-panel-header"
            style={{
              textAlign: 'center',
              fontSize: '16px',
              width: '300px',
              height: '30.0238px'
            }}
          >
            <h3
              style={{
                width: '300px',
                fontSize: '18px'
              }}
            >
              <PieChartIcon size={18} style={{ marginRight: '0.5rem', verticalAlign: 'middle', opacity: 0.7 }} />
              Revenue by Plan
            </h3>
          </div>
          {renderPieChart()}
        </div>
      </div>
    </div>
  );
};

export default FinanceRevenue;
