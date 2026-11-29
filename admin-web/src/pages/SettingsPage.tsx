
import { useState } from 'react';
import {
  Settings,
  UserRound,
  Bell,
  ShieldCheck,
  Palette,
  GraduationCap,
  Clock,
  Save,
  RotateCcw,
  CheckCircle2,
  Info,
  LockKeyhole,
  Mail,
  CalendarDays,
  Eye,
  EyeOff,
  Monitor,
  Moon,
  Sun,
  Database,
  Globe,
  SlidersHorizontal,
  X,
} from 'lucide-react';

type ToggleProps = {
  label: string;
  description: string;
  checked: boolean;
  onChange: (value: boolean) => void;
};

function Toggle({ label, description, checked, onChange }: ToggleProps) {
  return (
    <div className="flex items-center justify-between gap-4 py-4">
      <div>
        <p className="text-sm font-semibold text-slate-800">{label}</p>
        <p className="mt-1 text-xs leading-5 text-slate-500">{description}</p>
      </div>
      <button
        type="button"
        role="switch"
        aria-checked={checked}
        aria-label={label}
        onClick={() => onChange(!checked)}
        className={`relative h-6 w-11 shrink-0 rounded-full transition ${
          checked ? 'bg-violet-600' : 'bg-slate-300'
        }`}
      >
        <span
          className={`absolute top-1 h-4 w-4 rounded-full bg-white shadow transition-all ${
            checked ? 'left-6' : 'left-1'
          }`}
        />
      </button>
    </div>
  );
}

const defaultSettings = {
  displayName: 'Teacher Admin',
  department: 'Information Technology',
  college: 'Government Polytechnic Mumbai',
  email: '',
  notifications: true,
  urgentAlerts: true,
  emailUpdates: false,
  attendanceReminders: true,
  confirmBeforeDelete: true,
  compactTables: false,
  showDemoLabels: true,
  defaultSemester: 'Semester 5',
  defaultShift: 'First Shift',
  defaultDivision: 'A',
  attendanceThreshold: '75',
  theme: 'Light',
  language: 'English',
};

export function SettingsPage() {
  const [settings, setSettings] = useState(defaultSettings);
  const [activeSection, setActiveSection] = useState('General');
  const [showEmail, setShowEmail] = useState(true);
  const [saved, setSaved] = useState(false);
  const [message, setMessage] = useState('');

  function update<K extends keyof typeof defaultSettings>(
    key: K,
    value: (typeof defaultSettings)[K]
  ) {
    setSettings((current) => ({ ...current, [key]: value }));
    setSaved(false);
    setMessage('');
  }

  function saveSettings() {
    try {
      // Browser-only preferences. This does not save to the backend.
      if (typeof window !== 'undefined') {
        window.localStorage.setItem('mygpm-teacher-settings', JSON.stringify(settings));
      }
      setSaved(true);
      setMessage('Your preferences were saved in this browser.');
    } catch {
      setSaved(false);
      setMessage('Could not save browser preferences. Check browser storage settings.');
    }
  }

  function resetSettings() {
    if (!window.confirm('Reset all settings to their default values?')) return;
    setSettings(defaultSettings);
    setSaved(false);
    setMessage('Settings restored to defaults. Click Save Settings to save them.');
  }

  const sections = [
    { name: 'General', icon: SlidersHorizontal, color: 'text-violet-700 bg-violet-100' },
    { name: 'Profile', icon: UserRound, color: 'text-blue-700 bg-blue-100' },
    { name: 'Notifications', icon: Bell, color: 'text-amber-700 bg-amber-100' },
    { name: 'Academic Defaults', icon: GraduationCap, color: 'text-emerald-700 bg-emerald-100' },
    { name: 'Appearance', icon: Palette, color: 'text-pink-700 bg-pink-100' },
    { name: 'Privacy & Security', icon: ShieldCheck, color: 'text-cyan-700 bg-cyan-100' },
  ];

  return (
    <div className="min-h-screen bg-[#f5f7fc] px-4 py-6 sm:px-6 lg:px-8">
      <div className="mx-auto max-w-[1450px] space-y-6">
        <header className="flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
          <div>
            <p className="text-sm font-semibold text-violet-700">Administration</p>
            <h1 className="mt-1 text-3xl font-bold tracking-tight text-slate-900">
              Settings
            </h1>
            <p className="mt-2 text-sm text-slate-500">
              Manage your teacher portal preferences, academic defaults and display options.
            </p>
          </div>
          <div className="flex gap-2">
            <button
              type="button"
              onClick={resetSettings}
              className="inline-flex items-center gap-2 rounded-lg border border-slate-200 bg-white px-4 py-2.5 text-sm font-semibold text-slate-700 hover:bg-slate-50"
            >
              <RotateCcw className="h-4 w-4" />
              Reset
            </button>
            <button
              type="button"
              onClick={saveSettings}
              className="inline-flex items-center gap-2 rounded-lg bg-violet-700 px-4 py-2.5 text-sm font-semibold text-white shadow-sm hover:bg-violet-800"
            >
              <Save className="h-4 w-4" />
              Save Settings
            </button>
          </div>
        </header>

        {message && (
          <div className={`flex items-center gap-2 rounded-xl border px-4 py-3 text-sm ${
            saved
              ? 'border-emerald-200 bg-emerald-50 text-emerald-800'
              : 'border-blue-200 bg-blue-50 text-blue-800'
          }`}>
            {saved ? <CheckCircle2 className="h-5 w-5" /> : <Info className="h-5 w-5" />}
            <span>{message}</span>
            <button type="button" onClick={() => setMessage('')} className="ml-auto" aria-label="Dismiss message">
              <X className="h-4 w-4" />
            </button>
          </div>
        )}

        {/* Overview cards */}
        <section className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
          {[
            {
              title: 'Account',
              value: settings.displayName || 'Teacher Admin',
              caption: 'Portal profile preferences',
              icon: UserRound,
              style: 'bg-blue-100 text-blue-700',
              bg: 'from-blue-50 to-white',
              border: 'border-blue-100',
            },
            {
              title: 'Notifications',
              value: settings.notifications ? 'Enabled' : 'Disabled',
              caption: 'Portal notification preference',
              icon: Bell,
              style: 'bg-amber-100 text-amber-700',
              bg: 'from-amber-50 to-white',
              border: 'border-amber-100',
            },
            {
              title: 'Default Class',
              value: `${settings.defaultDivision} · ${settings.defaultSemester.replace('Semester ', 'Sem ')}`,
              caption: settings.defaultShift,
              icon: GraduationCap,
              style: 'bg-emerald-100 text-emerald-700',
              bg: 'from-emerald-50 to-white',
              border: 'border-emerald-100',
            },
            {
              title: 'Appearance',
              value: settings.theme,
              caption: `${settings.language} interface preference`,
              icon: Palette,
              style: 'bg-pink-100 text-pink-700',
              bg: 'from-pink-50 to-white',
              border: 'border-pink-100',
            },
          ].map((card) => {
            const Icon = card.icon;
            return (
              <article
                key={card.title}
                className={`rounded-2xl border bg-gradient-to-br ${card.bg} ${card.border} p-5 shadow-sm`}
              >
                <div className="flex h-11 w-11 items-center justify-center rounded-xl">
                  <span className={`flex h-11 w-11 items-center justify-center rounded-xl ${card.style}`}>
                    <Icon className="h-5 w-5" />
                  </span>
                </div>
                <p className="mt-4 text-sm font-medium text-slate-500">{card.title}</p>
                <p className="mt-1 truncate text-xl font-bold text-slate-900">{card.value}</p>
                <p className="mt-1 text-xs text-slate-500">{card.caption}</p>
              </article>
            );
          })}
        </section>

        <div className="grid items-start gap-6 lg:grid-cols-[250px_minmax(0,1fr)]">
          {/* Settings navigation */}
          <aside className="rounded-2xl border border-slate-200 bg-white p-3 shadow-sm">
            <p className="px-3 py-3 text-[10px] font-bold uppercase tracking-widest text-slate-400">
              Settings menu
            </p>
            <nav className="space-y-1">
              {sections.map((section) => {
                const Icon = section.icon;
                const active = activeSection === section.name;
                return (
                  <button
                    key={section.name}
                    type="button"
                    onClick={() => setActiveSection(section.name)}
                    className={`flex w-full items-center gap-3 rounded-xl px-3 py-3 text-left text-sm font-semibold transition ${
                      active
                        ? 'bg-violet-50 text-violet-800'
                        : 'text-slate-600 hover:bg-slate-50'
                    }`}
                  >
                    <span className={`flex h-9 w-9 items-center justify-center rounded-lg ${section.color}`}>
                      <Icon className="h-4 w-4" />
                    </span>
                    <span className="flex-1">{section.name}</span>
                    {active && <span className="h-2 w-2 rounded-full bg-violet-600" />}
                  </button>
                );
              })}
            </nav>

            <div className="mt-4 rounded-xl bg-gradient-to-br from-violet-700 to-indigo-700 p-4 text-white">
              <ShieldCheck className="h-6 w-6" />
              <p className="mt-3 text-sm font-bold">Teacher access</p>
              <p className="mt-1 text-xs leading-5 text-violet-100">
                Account permissions are managed separately from display preferences.
              </p>
            </div>
          </aside>

          {/* Settings content */}
          <div className="space-y-5">
            {activeSection === 'General' && (
              <>
                <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6">
                  <div className="flex items-center gap-3 border-b border-slate-100 pb-4">
                    <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-violet-100 text-violet-700">
                      <Settings className="h-5 w-5" />
                    </div>
                    <div>
                      <h2 className="font-bold text-slate-900">General preferences</h2>
                      <p className="mt-1 text-xs text-slate-500">Basic portal information and preferences.</p>
                    </div>
                  </div>

                  <div className="mt-5 grid gap-5 sm:grid-cols-2">
                    <label className="text-sm font-medium text-slate-700">
                      Portal display name
                      <input value={settings.displayName} onChange={(e) => update('displayName', e.target.value)} className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 px-3 outline-none focus:border-violet-400" />
                    </label>
                    <label className="text-sm font-medium text-slate-700">
                      Language
                      <select value={settings.language} onChange={(e) => update('language', e.target.value)} className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 bg-white px-3">
                        <option>English</option>
                        <option>Hindi</option>
                        <option>Marathi</option>
                      </select>
                    </label>
                  </div>
                </section>

                <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6">
                  <h2 className="font-bold text-slate-900">Quick preferences</h2>
                  <p className="mt-1 text-xs text-slate-500">Control how information appears across the portal.</p>
                  <div className="mt-2 divide-y divide-slate-100">
                    <Toggle label="Show demo data labels" description="Clearly identify preview data in sample modules." checked={settings.showDemoLabels} onChange={(v) => update('showDemoLabels', v)} />
                    <Toggle label="Compact tables" description="Use tighter spacing in large student and report tables." checked={settings.compactTables} onChange={(v) => update('compactTables', v)} />
                    <Toggle label="Confirm before deleting" description="Ask for confirmation before removing records." checked={settings.confirmBeforeDelete} onChange={(v) => update('confirmBeforeDelete', v)} />
                  </div>
                </section>
              </>
            )}

            {activeSection === 'Profile' && (
              <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6">
                <div className="flex items-center gap-3 border-b border-slate-100 pb-4">
                  <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-blue-100 text-blue-700">
                    <UserRound className="h-5 w-5" />
                  </div>
                  <div>
                    <h2 className="font-bold text-slate-900">Profile preferences</h2>
                    <p className="mt-1 text-xs text-slate-500">Update the display details used in this preview.</p>
                  </div>
                </div>

                <div className="mt-5 flex items-center gap-4 rounded-xl bg-blue-50 p-4">
                  <div className="flex h-14 w-14 items-center justify-center rounded-2xl bg-blue-700 text-lg font-bold text-white">
                    {settings.displayName.trim().split(/\s+/).map((part) => part[0]).join('').slice(0, 2).toUpperCase() || 'TA'}
                  </div>
                  <div>
                    <p className="font-bold text-slate-900">{settings.displayName || 'Teacher Admin'}</p>
                    <p className="mt-1 text-xs text-slate-500">{settings.department}</p>
                    <span className="mt-2 inline-flex rounded-full bg-white px-2.5 py-1 text-[10px] font-semibold text-blue-700">Teacher Portal</span>
                  </div>
                </div>

                <div className="mt-5 space-y-4">
                  <label className="block text-sm font-medium text-slate-700">
                    Display name
                    <input value={settings.displayName} onChange={(e) => update('displayName', e.target.value)} className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 px-3 outline-none focus:border-blue-400" />
                  </label>
                  <label className="block text-sm font-medium text-slate-700">
                    Department
                    <input value={settings.department} onChange={(e) => update('department', e.target.value)} className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 px-3 outline-none focus:border-blue-400" />
                  </label>
                  <label className="block text-sm font-medium text-slate-700">
                    College / Institute
                    <input value={settings.college} onChange={(e) => update('college', e.target.value)} className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 px-3 outline-none focus:border-blue-400" />
                  </label>
                  <label className="block text-sm font-medium text-slate-700">
                    Contact email
                    <input type="email" value={settings.email} onChange={(e) => update('email', e.target.value)} placeholder="teacher@college.edu.in" className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 px-3 outline-none focus:border-blue-400" />
                  </label>
                  <p className="text-xs leading-5 text-slate-400">
                    These fields only update the local settings preview. They do not change your authenticated Supabase account.
                  </p>
                </div>
              </section>
            )}

            {activeSection === 'Notifications' && (
              <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6">
                <div className="flex items-center gap-3 border-b border-slate-100 pb-4">
                  <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-amber-100 text-amber-700">
                    <Bell className="h-5 w-5" />
                  </div>
                  <div>
                    <h2 className="font-bold text-slate-900">Notification preferences</h2>
                    <p className="mt-1 text-xs text-slate-500">Choose which alerts you want enabled in the planned portal.</p>
                  </div>
                </div>

                <div className="mt-2 divide-y divide-slate-100">
                  <Toggle label="Portal notifications" description="General notices and administrative updates." checked={settings.notifications} onChange={(v) => update('notifications', v)} />
                  <Toggle label="Urgent alerts" description="High-priority notices and important announcements." checked={settings.urgentAlerts} onChange={(v) => update('urgentAlerts', v)} />
                  <Toggle label="Email updates" description="Receive updates by email when email integration is configured." checked={settings.emailUpdates} onChange={(v) => update('emailUpdates', v)} />
                  <Toggle label="Attendance reminders" description="Reminders for scheduled attendance activities." checked={settings.attendanceReminders} onChange={(v) => update('attendanceReminders', v)} />
                </div>

                <div className="mt-4 rounded-xl border border-amber-200 bg-amber-50 p-4 text-xs leading-5 text-amber-800">
                  <Info className="mr-1 inline h-4 w-4" />
                  These switches save preferences only. Actual email, push notifications and reminders need backend or notification-service integration.
                </div>
              </section>
            )}

            {activeSection === 'Academic Defaults' && (
              <>
                <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6">
                  <div className="flex items-center gap-3 border-b border-slate-100 pb-4">
                    <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-emerald-100 text-emerald-700">
                      <GraduationCap className="h-5 w-5" />
                    </div>
                    <div>
                      <h2 className="font-bold text-slate-900">Default class settings</h2>
                      <p className="mt-1 text-xs text-slate-500">Choose the class filters used as your preferred defaults.</p>
                    </div>
                  </div>

                  <div className="mt-5 grid gap-5 sm:grid-cols-2">
                    <label className="text-sm font-medium text-slate-700">
                      Default semester
                      <select value={settings.defaultSemester} onChange={(e) => update('defaultSemester', e.target.value)} className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 bg-white px-3">
                        <option>Semester 1</option>
                        <option>Semester 2</option>
                        <option>Semester 3</option>
                        <option>Semester 4</option>
                        <option>Semester 5</option>
                        <option>Semester 6</option>
                      </select>
                    </label>
                    <label className="text-sm font-medium text-slate-700">
                      Default shift
                      <select value={settings.defaultShift} onChange={(e) => update('defaultShift', e.target.value)} className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 bg-white px-3">
                        <option>First Shift</option>
                        <option>Second Shift</option>
                      </select>
                    </label>
                    <label className="text-sm font-medium text-slate-700">
                      Default division
                      <select value={settings.defaultDivision} onChange={(e) => update('defaultDivision', e.target.value)} className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 bg-white px-3">
                        <option>A</option>
                        <option>B</option>
                        <option>C</option>
                      </select>
                    </label>
                    <label className="text-sm font-medium text-slate-700">
                      Attendance threshold (%)
                      <input type="number" min="1" max="100" value={settings.attendanceThreshold} onChange={(e) => update('attendanceThreshold', e.target.value)} className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 px-3" />
                    </label>
                  </div>
                </section>

                <section className="rounded-2xl border border-emerald-100 bg-gradient-to-br from-emerald-50 to-white p-5 sm:p-6">
                  <div className="flex items-center gap-3">
                    <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-emerald-100 text-emerald-700">
                      <CalendarDays className="h-5 w-5" />
                    </div>
                    <div>
                      <h2 className="font-bold text-slate-900">Current default selection</h2>
                      <p className="mt-1 text-xs text-slate-500">A quick preview of your academic preferences.</p>
                    </div>
                  </div>
                  <div className="mt-5 grid gap-3 sm:grid-cols-3">
                    {[
                      { label: 'Semester', value: settings.defaultSemester },
                      { label: 'Division / Shift', value: `${settings.defaultDivision} · ${settings.defaultShift}` },
                      { label: 'Attendance threshold', value: `${settings.attendanceThreshold}%` },
                    ].map((item) => (
                      <div key={item.label} className="rounded-xl border border-emerald-100 bg-white p-4">
                        <p className="text-xs text-slate-500">{item.label}</p>
                        <p className="mt-2 font-bold text-slate-900">{item.value}</p>
                      </div>
                    ))}
                  </div>
                </section>
              </>
            )}

            {activeSection === 'Appearance' && (
              <>
                <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6">
                  <div className="flex items-center gap-3 border-b border-slate-100 pb-4">
                    <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-pink-100 text-pink-700">
                      <Palette className="h-5 w-5" />
                    </div>
                    <div>
                      <h2 className="font-bold text-slate-900">Appearance</h2>
                      <p className="mt-1 text-xs text-slate-500">Choose your preferred display theme.</p>
                    </div>
                  </div>

                  <div className="mt-5 grid gap-4 sm:grid-cols-3">
                    {[
                      { name: 'Light', icon: Sun, description: 'Bright background' },
                      { name: 'Dark', icon: Moon, description: 'Dark background' },
                      { name: 'System', icon: Monitor, description: 'Follow device preference' },
                    ].map((theme) => {
                      const Icon = theme.icon;
                      const active = settings.theme === theme.name;
                      return (
                        <button
                          key={theme.name}
                          type="button"
                          onClick={() => update('theme', theme.name)}
                          className={`rounded-xl border p-4 text-left transition ${
                            active ? 'border-violet-500 bg-violet-50 ring-2 ring-violet-100' : 'border-slate-200 hover:bg-slate-50'
                          }`}
                        >
                          <div className="flex items-center justify-between">
                            <Icon className="h-6 w-6 text-violet-700" />
                            {active && <CheckCircle2 className="h-4 w-4 text-violet-700" />}
                          </div>
                          <p className="mt-4 text-sm font-bold text-slate-800">{theme.name}</p>
                          <p className="mt-1 text-xs text-slate-500">{theme.description}</p>
                        </button>
                      );
                    })}
                  </div>
                  <p className="mt-4 text-xs leading-5 text-slate-400">
                    Theme selection is stored as a preference. Applying a full dark theme across every page needs additional theme integration.
                  </p>
                </section>
              </>
            )}

            {activeSection === 'Privacy & Security' && (
              <>
                <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6">
                  <div className="flex items-center gap-3 border-b border-slate-100 pb-4">
                    <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-cyan-100 text-cyan-700">
                      <ShieldCheck className="h-5 w-5" />
                    </div>
                    <div>
                      <h2 className="font-bold text-slate-900">Privacy & security</h2>
                      <p className="mt-1 text-xs text-slate-500">Review account security and safe-use options.</p>
                    </div>
                  </div>

                  <div className="mt-5 space-y-4">
                    <div className="flex items-start gap-3 rounded-xl border border-emerald-200 bg-emerald-50 p-4">
                      <ShieldCheck className="mt-0.5 h-5 w-5 shrink-0 text-emerald-700" />
                      <div>
                        <p className="text-sm font-semibold text-emerald-900">Authenticated access</p>
                        <p className="mt-1 text-xs leading-5 text-emerald-800">
                          Sign-in and administrative access are handled by the app's authentication and backend policies, not by these display settings.
                        </p>
                      </div>
                    </div>

                    <div className="flex items-start gap-3 rounded-xl border border-slate-200 p-4">
                      <LockKeyhole className="mt-0.5 h-5 w-5 shrink-0 text-slate-600" />
                      <div className="flex-1">
                        <p className="text-sm font-semibold text-slate-800">Password and sign-in</p>
                        <p className="mt-1 text-xs leading-5 text-slate-500">
                          Password changes and account recovery should use the configured authentication provider.
                        </p>
                      </div>
                      <span className="rounded-full bg-slate-100 px-2 py-1 text-[10px] font-semibold text-slate-500">Backend</span>
                    </div>

                    <div className="flex items-start gap-3 rounded-xl border border-slate-200 p-4">
                      <Database className="mt-0.5 h-5 w-5 shrink-0 text-slate-600" />
                      <div className="flex-1">
                        <p className="text-sm font-semibold text-slate-800">Database permissions</p>
                        <p className="mt-1 text-xs leading-5 text-slate-500">
                          Student records, attendance and CR actions must be protected by server-side authorization and database policies.
                        </p>
                      </div>
                      <span className="rounded-full bg-slate-100 px-2 py-1 text-[10px] font-semibold text-slate-500">Backend</span>
                    </div>

                    <div className="flex items-start gap-3 rounded-xl border border-slate-200 p-4">
                      <Eye className="mt-0.5 h-5 w-5 shrink-0 text-slate-600" />
                      <div className="flex-1">
                        <p className="text-sm font-semibold text-slate-800">Browser storage</p>
                        <p className="mt-1 text-xs leading-5 text-slate-500">
                          Only the preferences saved by this page are stored in browser local storage. Avoid storing passwords or sensitive student data there.
                        </p>
                      </div>
                    </div>
                  </div>
                </section>
              </>
            )}

            <div className="flex flex-col justify-between gap-3 rounded-2xl border border-slate-200 bg-white p-4 shadow-sm sm:flex-row sm:items-center">
              <div className="flex items-center gap-2 text-xs text-slate-500">
                <Info className="h-4 w-4 shrink-0" />
                <span>Changes apply to this settings preview. Save to store preferences in this browser.</span>
              </div>
              <button
                type="button"
                onClick={saveSettings}
                className="inline-flex items-center justify-center gap-2 rounded-lg bg-violet-700 px-5 py-2.5 text-sm font-semibold text-white hover:bg-violet-800"
              >
                <Save className="h-4 w-4" />
                Save Preferences
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
