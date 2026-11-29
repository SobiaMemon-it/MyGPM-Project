
import React from 'react';
import {
  Users,
  UserPlus,
  CalendarCheck,
  ShieldCheck,
  BookOpen,
  FileText,
  LayoutDashboard,
  CalendarRange,
  GraduationCap,
  Settings,
  ChevronRight,
  Database,
  Library,
} from 'lucide-react';

interface SidebarProps {
  activeTab: string;
  setActiveTab: (tab: string) => void;
}

const navGroups = [
  {
    title: '',
    items: [
      { id: 'dashboard', label: 'Dashboard', icon: LayoutDashboard },
    ],
  },
  {
    title: 'Student Management',
    items: [
      { id: 'mass-provisioning', label: 'Mass Provisioning', icon: UserPlus },
      { id: 'academic-terms', label: 'Academic Terms & Rollover', icon: CalendarRange },
      { id: 'student-directory', label: 'Student Directory', icon: Users },
    ],
  },
  {
    title: 'Academic Operations',
    items: [
      { id: 'attendance-reports', label: 'Attendance & Defaulters', icon: CalendarCheck },
      { id: 'cr-management', label: 'CR Role Management', icon: ShieldCheck },
      { id: 'timetable', label: 'Timetable & Teachers', icon: BookOpen },
      { id: 'notices', label: 'Notices & Circulars', icon: FileText },
      { id: 'content-management', label: 'Content Management', icon: Library },
    ],
  },
  {
    title: 'Administration',
    items: [
      { id: 'data-explorer', label: 'Data Explorer', icon: Database },
    ],
  },
];

export const Sidebar: React.FC<SidebarProps> = ({
  activeTab,
  setActiveTab,
}) => {
  return (
    <aside className="sticky top-0 z-40 flex h-screen w-[248px] shrink-0 flex-col border-r border-[#e7eaf1] bg-white">
      {/* GPM branding stays visible across all pages */}
      <div className="flex h-[76px] shrink-0 items-center gap-3 border-b border-[#edf0f5] px-4">
  <div className="flex h-14 w-14 shrink-0 items-center justify-center overflow-hidden rounded-xl border border-slate-200 bg-white p-1.5">
    <img
      src="/gpm-logo.png"
      alt="Government Polytechnic Mumbai logo"
      className="h-full w-full object-contain"
    />
  </div>

  <div className="min-w-0">
    <p className="text-[17px] font-extrabold tracking-tight text-[#202b3c]">
      MyGPM
    </p>
    <p className="mt-0.5 text-[10px] font-medium tracking-wide text-[#8490a5]">
      TEACHER PORTAL
    </p>
    <p className="mt-0.5 text-[10px] leading-4 text-[#8490a5]">
      Government Polytechnic, Mumbai
    </p>
  </div>


        <div className="min-w-0">
          
        </div>
      </div>

      <nav className="flex-1 space-y-5 overflow-y-auto px-3 py-5">
        {navGroups.map((group, groupIndex) => (
          <div key={group.title || `main-${groupIndex}`}>
            {group.title && (
              <p className="mb-2 px-3 text-[10px] font-bold uppercase tracking-[0.11em] text-[#96a1b4]">
                {group.title}
              </p>
            )}

            <div className="space-y-1">
              {group.items.map((item) => {
                const Icon = item.icon;
                const isActive = activeTab === item.id;

                return (
                  <button
                    key={item.id}
                    type="button"
                    onClick={() => setActiveTab(item.id)}
                    aria-current={isActive ? 'page' : undefined}
                    className={`group flex min-h-[42px] w-full items-center gap-3 rounded-xl px-3 text-left text-[12px] font-semibold transition-colors ${
                      isActive
                        ? 'bg-[#eaf0ff] text-[#3158db]'
                        : 'text-[#566174] hover:bg-[#f5f7fc] hover:text-[#263858]'
                    }`}
                  >
                    <Icon
                      size={17}
                      strokeWidth={isActive ? 2.3 : 1.9}
                      className={
                        isActive
                          ? 'text-[#3b63ed]'
                          : 'text-[#77849a]'
                      }
                    />

                    <span className="min-w-0 flex-1 leading-5">
                      {item.label}
                    </span>

                    {isActive && (
                      <ChevronRight
                        size={14}
                        className="shrink-0 text-[#6684ee]"
                      />
                    )}
                  </button>
                );
              })}
            </div>
          </div>
        ))}
      </nav>

      <div className="shrink-0 border-t border-[#edf0f5] p-3">
        <button
          type="button"
          onClick={() => setActiveTab('settings')}
          className={`flex min-h-[42px] w-full items-center gap-3 rounded-xl px-3 text-left text-xs font-semibold transition-colors ${
            activeTab === 'settings'
              ? 'bg-[#eaf0ff] text-[#3158db]'
              : 'text-[#667287] hover:bg-[#f5f7fc]'
          }`}
        >
          <Settings size={17} />
          Settings
          {activeTab === 'settings' && (
            <ChevronRight size={14} className="ml-auto" />
          )}
        </button>

        <div className="mt-3 flex items-center gap-2 rounded-xl bg-[#f6f8fc] px-3 py-3">
          <span className="h-2 w-2 shrink-0 rounded-full bg-emerald-500" />
          <div className="min-w-0">
            <p className="truncate text-[11px] font-semibold text-[#48566c]">
              Government Polytechnic
            </p>
            <p className="mt-0.5 text-[10px] text-[#8b96a8]">
              Mumbai · Information Technology
            </p>
          </div>
        </div>
      </div>
    </aside>
  );
};
