
import React, { useEffect, useRef, useState } from 'react';

import {
  Bell,
  ChevronDown,
  School,
  UserRound,
  Settings,
  LogOut,
  CheckCheck,
  CalendarDays,
  FileText,
  ClipboardList,
  X,
  Check,
  CircleUserRound,
  Info,
} from 'lucide-react';

interface HeaderProps {
  activeTab: string;
  setActiveTab?: (tab: string) => void;
}

const pageTitles: Record<string, string> = {
  dashboard: 'MyGPM Admin Portal',
  'mass-provisioning': 'Mass Provisioning',
  'academic-terms': 'Academic Terms & Rollover',
  'student-directory': 'Student Directory',
  'attendance-reports': 'Attendance & Defaulters',
  'cr-management': 'CR Role Management',
  timetable: 'Timetable & Teachers',
  notices: 'Notices & Circulars',
  'content-management': 'Content Management',
  'data-explorer': 'Data Explorer',
  settings: 'Settings',
  profile: 'My Profile',
  'about-mygpm': 'About MyGPM',
};

type NotificationItem = {
  id: number;
  title: string;
  description: string;
  time: string;
  type: 'attendance' | 'notice' | 'academic';
  unread: boolean;
};

const initialNotifications: NotificationItem[] = [
  {
    id: 1,
    title: 'Attendance report ready',
    description: 'The latest attendance summary is ready to review.',
    time: '10 min ago',
    type: 'attendance',
    unread: true,
  },
  {
    id: 2,
    title: 'New notice published',
    description: 'A department notice was added to the portal.',
    time: '1 hour ago',
    type: 'notice',
    unread: true,
  },
  {
    id: 3,
    title: 'Academic term reminder',
    description: 'Review the current academic term configuration.',
    time: 'Yesterday',
    type: 'academic',
    unread: true,
  },
];

export const Header: React.FC<HeaderProps> = ({
  activeTab,
  setActiveTab,
}) => {
  const [openPanel, setOpenPanel] = useState<
    'notifications' | 'profile' | null
  >(null);

  const [notifications, setNotifications] = useState(initialNotifications);
  const [showAllNotifications, setShowAllNotifications] = useState(false);

  const notificationRef = useRef<HTMLDivElement>(null);
  const profileRef = useRef<HTMLDivElement>(null);

  const title = pageTitles[activeTab] ?? 'MyGPM Admin Portal';
  const unreadCount = notifications.filter((item) => item.unread).length;

  useEffect(() => {
    const handleOutsideClick = (event: MouseEvent) => {
      const target = event.target as Node;

      if (
        !notificationRef.current?.contains(target) &&
        !profileRef.current?.contains(target)
      ) {
        setOpenPanel(null);
      }
    };

    const handleEscape = (event: KeyboardEvent) => {
      if (event.key === 'Escape') setOpenPanel(null);
    };

    document.addEventListener('mousedown', handleOutsideClick);
    document.addEventListener('keydown', handleEscape);

    return () => {
      document.removeEventListener('mousedown', handleOutsideClick);
      document.removeEventListener('keydown', handleEscape);
    };
  }, []);

  const navigate = (tab: string) => {
    setOpenPanel(null);

    if (setActiveTab) {
      setActiveTab(tab);
    } else {
      window.dispatchEvent(
        new CustomEvent('mygpm:navigate', { detail: { tab } })
      );
    }
  };

  const markAllAsRead = () => {
    setNotifications((current) =>
      current.map((item) => ({ ...item, unread: false }))
    );
  };

  const markAsRead = (id: number) => {
    setNotifications((current) =>
      current.map((item) =>
        item.id === id ? { ...item, unread: false } : item
      )
    );
  };

  const notificationIcon = (type: NotificationItem['type']) => {
    if (type === 'attendance') {
      return <ClipboardList size={17} />;
    }

    if (type === 'notice') {
      return <FileText size={17} />;
    }

    return <CalendarDays size={17} />;
  };

  return (
    <header className="sticky top-0 z-30 flex h-[68px] items-center justify-between gap-3 border-b border-[#e7eaf1] bg-white/95 px-4 backdrop-blur-md sm:gap-4 sm:px-7 lg:px-8">
      {/* Page title */}
      <div className="flex min-w-0 items-center gap-3">
        <div className="hidden h-8 w-8 shrink-0 items-center justify-center rounded-lg bg-[#eef2ff] text-[#3b63ed] sm:flex">
          <School size={17} />
        </div>

        <div className="min-w-0">
          <h1 className="truncate text-[15px] font-bold tracking-tight text-[#202b3c] sm:text-base">
            {title}
          </h1>

          <p className="mt-0.5 hidden text-[11px] text-[#8994a7] sm:block">
            Government Polytechnic Mumbai
          </p>
        </div>
      </div>

      {/* Right-side actions */}
      <div className="flex shrink-0 items-center gap-2 sm:gap-4">
        {/* Notifications */}
        <div className="relative" ref={notificationRef}>
          <button
            type="button"
            aria-label="Notifications"
            aria-expanded={openPanel === 'notifications'}
            title="Notifications"
            onClick={() =>
              setOpenPanel((current) =>
                current === 'notifications' ? null : 'notifications'
              )
            }
            className={`relative flex h-10 w-10 items-center justify-center rounded-xl transition ${
              openPanel === 'notifications'
                ? 'bg-[#eaf0ff] text-[#3459d7]'
                : 'text-[#69778d] hover:bg-[#f3f5fa] hover:text-[#3459d7]'
            }`}
          >
            <Bell size={19} strokeWidth={1.8} />

            {unreadCount > 0 && (
              <span className="absolute right-1 top-1 flex h-[17px] min-w-[17px] items-center justify-center rounded-full border-2 border-white bg-[#e65e71] px-1 text-[9px] font-bold text-white">
                {unreadCount}
              </span>
            )}
          </button>

          {openPanel === 'notifications' && (
            <div className="absolute right-0 top-[50px] z-50 w-[min(360px,calc(100vw-24px))] overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-2xl shadow-slate-900/10">
              <div className="flex items-start justify-between border-b border-slate-100 px-4 py-4">
                <div>
                  <div className="flex items-center gap-2">
                    <h2 className="text-sm font-extrabold text-slate-800">
                      Notifications
                    </h2>

                    {unreadCount > 0 && (
                      <span className="rounded-full bg-blue-50 px-2 py-0.5 text-[10px] font-bold text-blue-700">
                        {unreadCount} new
                      </span>
                    )}
                  </div>

                  <p className="mt-1 text-[11px] text-slate-400">
                    Your recent portal activity
                  </p>
                </div>

                <button
                  onClick={() => setOpenPanel(null)}
                  aria-label="Close notifications"
                  className="rounded-lg p-1.5 text-slate-400 hover:bg-slate-100 hover:text-slate-700"
                >
                  <X size={16} />
                </button>
              </div>

              {notifications.length > 0 ? (
                <div className="max-h-[340px] overflow-y-auto">
                  {(showAllNotifications
                    ? notifications
                    : notifications.slice(0, 3)
                  ).map((item) => (
                    <div
                      key={item.id}
                      className={`flex gap-3 border-b border-slate-50 px-4 py-4 transition hover:bg-slate-50 ${
                        item.unread ? 'bg-blue-50/30' : ''
                      }`}
                    >
                      <div
                        className={`flex h-10 w-10 shrink-0 items-center justify-center rounded-xl ${
                          item.type === 'attendance'
                            ? 'bg-violet-50 text-violet-600'
                            : item.type === 'notice'
                              ? 'bg-blue-50 text-blue-600'
                              : 'bg-amber-50 text-amber-600'
                        }`}
                      >
                        {notificationIcon(item.type)}
                      </div>

                      <div className="min-w-0 flex-1">
                        <div className="flex items-start justify-between gap-2">
                          <p className="text-xs font-bold text-slate-800">
                            {item.title}
                          </p>

                          {item.unread && (
                            <span className="mt-1 h-2 w-2 shrink-0 rounded-full bg-blue-600" />
                          )}
                        </div>

                        <p className="mt-1 text-[11px] leading-5 text-slate-500">
                          {item.description}
                        </p>

                        <div className="mt-2 flex items-center justify-between gap-2">
                          <span className="text-[10px] text-slate-400">
                            {item.time}
                          </span>

                          {item.unread && (
                            <button
                              onClick={() => markAsRead(item.id)}
                              className="text-[10px] font-bold text-blue-600 hover:text-blue-800"
                            >
                              Mark read
                            </button>
                          )}
                        </div>
                      </div>
                    </div>
                  ))}
                </div>
              ) : (
                <div className="px-5 py-10 text-center">
                  <CheckCheck
                    className="mx-auto text-emerald-500"
                    size={28}
                  />

                  <p className="mt-3 text-sm font-bold text-slate-700">
                    All caught up!
                  </p>

                  <p className="mt-1 text-xs text-slate-400">
                    You have no notifications to review.
                  </p>
                </div>
              )}

              <div className="flex items-center justify-between gap-3 border-t border-slate-100 bg-slate-50/70 px-4 py-3">
                <button
                  onClick={() =>
                    setShowAllNotifications((current) => !current)
                  }
                  className="text-[11px] font-bold text-slate-600 hover:text-blue-600"
                >
                  {showAllNotifications
                    ? 'Show recent'
                    : 'View notifications'}
                </button>

                {unreadCount > 0 && (
                  <button
                    onClick={markAllAsRead}
                    className="inline-flex items-center gap-1.5 text-[11px] font-bold text-blue-600 hover:text-blue-800"
                  >
                    <CheckCheck size={13} />
                    Mark all as read
                  </button>
                )}
              </div>
            </div>
          )}
        </div>

        <div className="h-8 w-px bg-[#e7eaf1]" />

        {/* Profile dropdown */}
        <div className="relative" ref={profileRef}>
          <button
            type="button"
            onClick={() =>
              setOpenPanel((current) =>
                current === 'profile' ? null : 'profile'
              )
            }
            aria-label="Open profile menu"
            aria-expanded={openPanel === 'profile'}
            className={`flex items-center gap-2 rounded-xl py-1 pl-1 pr-1.5 text-left transition sm:gap-2.5 ${
              openPanel === 'profile'
                ? 'bg-[#f0f3ff]'
                : 'hover:bg-[#f7f8fc]'
            }`}
          >
            <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-gradient-to-br from-[#dfe7ff] to-[#cbd7ff] text-sm font-extrabold text-[#3459d7] ring-2 ring-white">
              A
            </span>

            <span className="hidden sm:block">
              <span className="block text-xs font-bold text-[#344055]">
                Teacher / Admin
              </span>

              <span className="mt-0.5 block text-[10px] text-[#8a95a8]">
                MyGPM Portal
              </span>
            </span>

            <ChevronDown
              size={15}
              className={`hidden text-[#8994a7] transition-transform sm:block ${
                openPanel === 'profile' ? 'rotate-180' : ''
              }`}
            />
          </button>

          {openPanel === 'profile' && (
            <div className="absolute right-0 top-[50px] z-50 w-[min(280px,calc(100vw-24px))] overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-2xl shadow-slate-900/10">
              <div className="bg-gradient-to-br from-[#edf2ff] to-white p-4">
                <div className="flex items-center gap-3">
                  <span className="flex h-12 w-12 shrink-0 items-center justify-center rounded-2xl bg-gradient-to-br from-[#4367ed] to-[#6d83f2] text-lg font-extrabold text-white shadow-md shadow-blue-200">
                    A
                  </span>

                  <div className="min-w-0">
                    <p className="truncate text-sm font-extrabold text-slate-800">
                      Teacher / Admin
                    </p>

                    <p className="mt-1 text-[11px] text-slate-500">
                      MyGPM Teacher Portal
                    </p>

                    <span className="mt-2 inline-flex items-center gap-1 rounded-full bg-emerald-50 px-2 py-1 text-[9px] font-bold text-emerald-700">
                      <span className="h-1.5 w-1.5 rounded-full bg-emerald-500" />
                      Portal session
                    </span>
                  </div>
                </div>
              </div>

              <div className="p-2">
                <button
                  onClick={() => navigate('profile')}
                  className="flex w-full items-center gap-3 rounded-xl px-3 py-3 text-left transition hover:bg-slate-50"
                >
                  <span className="flex h-9 w-9 items-center justify-center rounded-lg bg-blue-50 text-blue-600">
                    <CircleUserRound size={17} />
                  </span>

                  <span className="flex-1">
                    <span className="block text-xs font-bold text-slate-700">
                      My Profile
                    </span>

                    <span className="mt-1 block text-[10px] text-slate-400">
                      View account information
                    </span>
                  </span>

                  <ChevronDown
                    className="-rotate-90 text-slate-400"
                    size={14}
                  />
                </button>

                <button
                  onClick={() => navigate('settings')}
                  className="flex w-full items-center gap-3 rounded-xl px-3 py-3 text-left transition hover:bg-slate-50"
                >
                  <span className="flex h-9 w-9 items-center justify-center rounded-lg bg-violet-50 text-violet-600">
                    <Settings size={17} />
                  </span>

                  <span className="flex-1">
                    <span className="block text-xs font-bold text-slate-700">
                      Settings
                    </span>

                    <span className="mt-1 block text-[10px] text-slate-400">
                      Portal preferences
                    </span>
                  </span>

                  <ChevronDown
                    className="-rotate-90 text-slate-400"
                    size={14}
                  />
                </button>

                {/* About MyGPM */}
                <button
                  onClick={() => navigate('about-mygpm')}
                  className="flex w-full items-center gap-3 rounded-xl px-3 py-3 text-left transition hover:bg-slate-50"
                >
                  <span className="flex h-9 w-9 items-center justify-center rounded-lg bg-emerald-50 text-emerald-600">
                    <Info size={17} />
                  </span>

                  <span className="flex-1">
                    <span className="block text-xs font-bold text-slate-700">
                      About MyGPM
                    </span>

                    <span className="mt-1 block text-[10px] text-slate-400">
                      Meet the developers and explore our project
                    </span>
                  </span>

                  <ChevronDown
                    className="-rotate-90 text-slate-400"
                    size={14}
                  />
                </button>
              </div>

              <div className="border-t border-slate-100 p-2">
                <button
                  onClick={() => {
                    setOpenPanel(null);
                    window.dispatchEvent(new CustomEvent('mygpm:signout'));
                  }}
                  className="flex w-full items-center gap-3 rounded-xl px-3 py-3 text-left transition hover:bg-rose-50"
                >
                  <span className="flex h-9 w-9 items-center justify-center rounded-lg bg-rose-50 text-rose-600">
                    <LogOut size={17} />
                  </span>

                  <span>
                    <span className="block text-xs font-bold text-rose-600">
                      Sign out
                    </span>

                    <span className="mt-1 block text-[10px] text-slate-400">
                      End your portal session
                    </span>
                  </span>
                </button>
              </div>
            </div>
          )}
        </div>
      </div>
    </header>
  );
};
