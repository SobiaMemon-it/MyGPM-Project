
import {
  LayoutDashboard,
  CalendarCheck,
  Bell,
  UserRound,
  Info,
} from 'lucide-react';

interface BottomNavProps {
  activeTab: string;
  setActiveTab: (tab: string) => void;
}

const navItems = [
  { id: 'dashboard', label: 'Home', icon: LayoutDashboard },
  { id: 'attendance-reports', label: 'Attendance', icon: CalendarCheck },
  { id: 'notices', label: 'Notices', icon: Bell },
  { id: 'profile', label: 'Profile', icon: UserRound },
  { id: 'about-mygpm', label: 'MyGPM App', icon: Info },
];

export function BottomNav({
  activeTab,
  setActiveTab,
}: BottomNavProps) {
  return (
    <nav className="gpm-bottom-nav" aria-label="Bottom navigation">
      {navItems.map(({ id, label, icon: Icon }) => {
        const isActive = activeTab === id;

        return (
          <button
            key={id}
            type="button"
            onClick={() => setActiveTab(id)}
            aria-current={isActive ? 'page' : undefined}
            className={`gpm-bottom-nav-item ${
              isActive ? 'active' : ''
            }`}
          >
            <Icon size={21} strokeWidth={isActive ? 2.3 : 1.8} />
            <span>{label}</span>
          </button>
        );
      })}
    </nav>
  );
}
