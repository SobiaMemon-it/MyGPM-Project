
import { useMemo, useState } from 'react';
import {
  Users,
  UserCheck,
  CalendarCheck,
  AlertTriangle,
  BookOpen,
  Bell,
  ChevronRight,
  ClipboardList,
  GraduationCap,
  ArrowUpRight,
  ArrowDownRight,
  Clock3,
  CalendarDays,
  FileText,
  UserPlus,
  ShieldCheck,
  TrendingUp,
  Activity,
  CheckCircle2,
  Sparkles,
  Search,
  Plus,
  ArrowRight,
} from 'lucide-react';

interface DashboardPageProps {
  onNavigate: (tab: string) => void;
}

const weeklyAttendance = [
  { day: 'Mon', value: 84 },
  { day: 'Tue', value: 92 },
  { day: 'Wed', value: 78 },
  { day: 'Thu', value: 88 },
  { day: 'Fri', value: 95 },
  { day: 'Sat', value: 72 },
];

const departmentData = [
  { name: 'Semester 1', value: 19, color: 'bg-blue-500' },
  { name: 'Semester 2', value: 14, color: 'bg-violet-500' },
  { name: 'Semester 3', value: 22, color: 'bg-cyan-500' },
  { name: 'Semester 4', value: 16, color: 'bg-amber-500' },
  { name: 'Semester 5', value: 18, color: 'bg-emerald-500' },
  { name: 'Semester 6', value: 11, color: 'bg-rose-400' },
];

const activities = [
  {
    icon: UserPlus,
    color: 'bg-blue-100 text-blue-700',
    title: 'Student directory',
    description: 'Student management module',
    time: 'Recently accessed',
  },
  {
    icon: CalendarCheck,
    color: 'bg-emerald-100 text-emerald-700',
    title: 'Attendance reports',
    description: 'Attendance analytics module',
    time: 'Available to review',
  },
  {
    icon: Bell,
    color: 'bg-violet-100 text-violet-700',
    title: 'Notices & circulars',
    description: 'College communication module',
    time: 'Ready to manage',
  },
];

const quickLinks = [
  {
    id: 'student-directory',
    title: 'Students',
    description: 'Search student records',
    icon: Users,
    color: 'bg-blue-100 text-blue-700',
    hover: 'hover:border-blue-300 hover:bg-blue-50',
  },
  {
    id: 'mass-provisioning',
    title: 'Provisioning',
    description: 'Manage student accounts',
    icon: UserPlus,
    color: 'bg-violet-100 text-violet-700',
    hover: 'hover:border-violet-300 hover:bg-violet-50',
  },
  {
    id: 'attendance-reports',
    title: 'Attendance',
    description: 'View attendance reports',
    icon: CalendarCheck,
    color: 'bg-emerald-100 text-emerald-700',
    hover: 'hover:border-emerald-300 hover:bg-emerald-50',
  },
  {
    id: 'cr-management',
    title: 'CR Management',
    description: 'Manage representatives',
    icon: ShieldCheck,
    color: 'bg-amber-100 text-amber-700',
    hover: 'hover:border-amber-300 hover:bg-amber-50',
  },
  {
    id: 'timetable',
    title: 'Timetable',
    description: 'Manage class schedules',
    icon: BookOpen,
    color: 'bg-cyan-100 text-cyan-700',
    hover: 'hover:border-cyan-300 hover:bg-cyan-50',
  },
  {
    id: 'notices',
    title: 'Notices',
    description: 'Create announcements',
    icon: Bell,
    color: 'bg-rose-100 text-rose-700',
    hover: 'hover:border-rose-300 hover:bg-rose-50',
  },
  {
    id: 'academic-terms',
    title: 'Academic Terms',
    description: 'Manage academic sessions',
    icon: GraduationCap,
    color: 'bg-indigo-100 text-indigo-700',
    hover: 'hover:border-indigo-300 hover:bg-indigo-50',
  },
  {
    id: 'content-management',
    title: 'Learning Resources',
    description: 'Organise study material',
    icon: FileText,
    color: 'bg-orange-100 text-orange-700',
    hover: 'hover:border-orange-300 hover:bg-orange-50',
  },
];

export function DashboardPage({ onNavigate }: DashboardPageProps) {
  const [selectedPeriod, setSelectedPeriod] = useState('This week');
  const [search, setSearch] = useState('');

  const filteredLinks = useMemo(() => {
    const query = search.trim().toLowerCase();

    return quickLinks.filter((link) =>
      `${link.title} ${link.description}`.toLowerCase().includes(query)
    );
  }, [search]);

  const metrics = [
    {
      title: 'Total Students',
      value: '1,248',
      change: '+8.2%',
      note: 'vs previous term',
      icon: Users,
      iconColor: 'text-blue-700',
      iconBg: 'bg-blue-100',
      cardBg: 'from-blue-50 to-white',
      border: 'border-blue-100',
      trend: 'up',
      progress: 78,
      progressColor: 'bg-blue-500',
    },
    {
      title: 'Faculty Members',
      value: '42',
      change: '+2',
      note: 'sample faculty count',
      icon: UserCheck,
      iconColor: 'text-violet-700',
      iconBg: 'bg-violet-100',
      cardBg: 'from-violet-50 to-white',
      border: 'border-violet-100',
      trend: 'up',
      progress: 65,
      progressColor: 'bg-violet-500',
    },
    {
      title: "Today's Attendance",
      value: '87.4%',
      change: '+3.1%',
      note: 'vs previous sample',
      icon: CalendarCheck,
      iconColor: 'text-emerald-700',
      iconBg: 'bg-emerald-100',
      cardBg: 'from-emerald-50 to-white',
      border: 'border-emerald-100',
      trend: 'up',
      progress: 87.4,
      progressColor: 'bg-emerald-500',
    },
    {
      title: 'Attendance Defaulters',
      value: '36',
      change: 'Needs review',
      note: 'illustrative count',
      icon: AlertTriangle,
      iconColor: 'text-amber-700',
      iconBg: 'bg-amber-100',
      cardBg: 'from-amber-50 to-white',
      border: 'border-amber-100',
      trend: 'down',
      progress: 28,
      progressColor: 'bg-amber-500',
    },
  ];

  return (
    <div className="min-h-screen bg-[#f5f7fc] px-4 py-6 sm:px-6 lg:px-8">
      <div className="mx-auto max-w-[1500px] space-y-7">

        {/* Welcome banner */}
        <section className="relative overflow-hidden rounded-2xl bg-gradient-to-r from-[#2349a6] via-[#365ed0] to-[#7356d9] p-6 text-white shadow-lg shadow-blue-200/50 sm:p-8">
          <div className="pointer-events-none absolute -right-12 -top-24 h-64 w-64 rounded-full border border-white/15" />
          <div className="pointer-events-none absolute -right-2 -top-12 h-44 w-44 rounded-full border border-white/10" />
          <div className="pointer-events-none absolute bottom-[-90px] right-[28%] h-48 w-48 rounded-full bg-white/5" />

          <div className="relative flex flex-col justify-between gap-6 lg:flex-row lg:items-center">
            <div className="max-w-2xl">
              <div className="inline-flex items-center gap-2 rounded-full border border-white/20 bg-white/10 px-3 py-1.5 text-xs font-medium text-blue-50">
                <Sparkles className="h-3.5 w-3.5" />
                STAFF ADMINISTRATION WORKSPACE
              </div>

              <h1 className="mt-5 text-3xl font-bold tracking-tight sm:text-4xl">
                Hello, welcome to MyGPM
              </h1>

              <p className="mt-3 max-w-xl text-sm leading-6 text-blue-100 sm:text-base">
                Your college operations, academic activity and management
                tools, all in one place.
              </p>

              <div className="mt-6 flex flex-wrap gap-3">
                <button
                  type="button"
                  onClick={() => onNavigate('student-directory')}
                  className="inline-flex items-center gap-2 rounded-lg bg-white px-4 py-2.5 text-sm font-semibold text-blue-800 transition hover:bg-blue-50"
                >
                  <Users className="h-4 w-4" />
                  Manage Students
                  <ArrowRight className="h-4 w-4" />
                </button>

                <button
                  type="button"
                  onClick={() => onNavigate('attendance-reports')}
                  className="inline-flex items-center gap-2 rounded-lg border border-white/30 bg-white/10 px-4 py-2.5 text-sm font-semibold text-white transition hover:bg-white/20"
                >
                  <Activity className="h-4 w-4" />
                  View Analytics
                </button>
              </div>
            </div>

            <div className="relative grid min-w-[220px] grid-cols-2 gap-3 lg:max-w-[280px]">
              <div className="rounded-xl border border-white/15 bg-white/10 p-4 backdrop-blur-sm">
                <GraduationCap className="h-6 w-6 text-blue-100" />
                <p className="mt-4 text-2xl font-bold">06</p>
                <p className="mt-1 text-xs text-blue-100">Semesters</p>
              </div>
              <div className="rounded-xl border border-white/15 bg-white/10 p-4 backdrop-blur-sm">
                <BookOpen className="h-6 w-6 text-blue-100" />
                <p className="mt-4 text-2xl font-bold">IT</p>
                <p className="mt-1 text-xs text-blue-100">Department</p>
              </div>
            </div>
          </div>
        </section>

        {/* Demo data warning */}
        <div className="flex items-start gap-3 rounded-xl border border-blue-100 bg-blue-50 px-4 py-3.5 text-sm text-blue-900">
          <Activity className="mt-0.5 h-5 w-5 shrink-0 text-blue-600" />
          <div>
            <p className="font-semibold">Dashboard preview mode</p>
            <p className="mt-0.5 leading-5 text-blue-800">
              Statistics and charts are illustrative sample data, not live
              college records.
            </p>
          </div>
        </div>

        {/* KPI cards */}
        <section>
          <div className="mb-4 flex flex-wrap items-end justify-between gap-3">
            <div>
              <h2 className="text-lg font-bold text-slate-900">
                At a glance
              </h2>
              <p className="mt-1 text-sm text-slate-500">
                An overview of key academic indicators
              </p>
            </div>
            <span className="rounded-full border border-slate-200 bg-white px-3 py-1.5 text-xs text-slate-500">
              Illustrative figures
            </span>
          </div>

          <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
            {metrics.map((metric) => {
              const Icon = metric.icon;

              return (
                <article
                  key={metric.title}
                  className={`rounded-2xl border bg-gradient-to-br ${metric.cardBg} ${metric.border} p-5 shadow-sm transition hover:-translate-y-0.5 hover:shadow-md`}
                >
                  <div className="flex items-start justify-between gap-3">
                    <div>
                      <p className="text-sm font-medium text-slate-500">
                        {metric.title}
                      </p>
                      <p className="mt-3 text-3xl font-bold tracking-tight text-slate-900">
                        {metric.value}
                      </p>
                    </div>

                    <div className={`flex h-11 w-11 shrink-0 items-center justify-center rounded-xl ${metric.iconBg} ${metric.iconColor}`}>
                      <Icon className="h-5 w-5" />
                    </div>
                  </div>

                  <div className="mt-4 flex min-h-5 items-center gap-1.5">
                    {metric.trend === 'up' ? (
                      <ArrowUpRight className="h-4 w-4 text-emerald-600" />
                    ) : (
                      <ArrowDownRight className="h-4 w-4 text-amber-600" />
                    )}
                    <span className="text-xs font-semibold text-slate-700">
                      {metric.change}
                    </span>
                    <span className="text-xs text-slate-400">
                      {metric.note}
                    </span>
                  </div>

                  <div className="mt-4 h-1.5 overflow-hidden rounded-full bg-slate-200/70">
                    <div
                      className={`h-full rounded-full ${metric.progressColor}`}
                      style={{ width: `${metric.progress}%` }}
                    />
                  </div>
                </article>
              );
            })}
          </div>
        </section>

        {/* Charts */}
        <section className="grid gap-5 xl:grid-cols-5">
          <article className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6 xl:col-span-3">
            <div className="flex flex-wrap items-start justify-between gap-3">
              <div>
                <div className="flex items-center gap-2">
                  <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-blue-100 text-blue-700">
                    <TrendingUp className="h-5 w-5" />
                  </div>
                  <div>
                    <h2 className="font-bold text-slate-900">
                      Attendance analytics
                    </h2>
                    <p className="mt-0.5 text-xs text-slate-500">
                      Illustrative daily attendance percentage
                    </p>
                  </div>
                </div>
              </div>

              <select
                value={selectedPeriod}
                onChange={(event) => setSelectedPeriod(event.target.value)}
                className="rounded-lg border border-slate-200 bg-white px-3 py-2 text-xs font-medium text-slate-600 outline-none focus:border-blue-400"
              >
                <option>This week</option>
                <option>Last week</option>
                <option>This month</option>
              </select>
            </div>

            <div className="mt-8 flex items-end justify-between gap-2">
              {weeklyAttendance.map((item, index) => {
                const adjustedValue =
                  selectedPeriod === 'Last week'
                    ? Math.max(45, item.value - (index % 2 === 0 ? 6 : -2))
                    : selectedPeriod === 'This month'
                      ? Math.max(45, item.value - (index % 3 === 0 ? 3 : -3))
                      : item.value;

                return (
                  <div
                    key={item.day}
                    className="flex min-w-0 flex-1 flex-col items-center gap-3"
                  >
                    <span className="text-[11px] font-semibold text-slate-600">
                      {adjustedValue}%
                    </span>
                    <div className="flex h-44 w-full max-w-[52px] items-end overflow-hidden rounded-t-lg bg-slate-100">
                      <div
                        className={`w-full rounded-t-lg transition-all duration-500 ${
                          index === 2
                            ? 'bg-gradient-to-t from-violet-600 to-violet-400'
                            : 'bg-gradient-to-t from-blue-700 to-blue-400'
                        }`}
                        style={{ height: `${adjustedValue}%` }}
                      />
                    </div>
                    <span className="text-xs font-medium text-slate-500">
                      {item.day}
                    </span>
                  </div>
                );
              })}
            </div>

            <div className="mt-6 flex flex-wrap items-center justify-between gap-3 rounded-xl bg-blue-50 px-4 py-3">
              <div className="flex items-center gap-2">
                <div className="h-2.5 w-2.5 rounded-full bg-blue-600" />
                <span className="text-xs font-medium text-slate-600">
                  Attendance rate
                </span>
              </div>
              <p className="text-xs text-blue-800">
                Sample visualisation · Not live data
              </p>
            </div>
          </article>

          <article className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6 xl:col-span-2">
            <div className="flex items-center gap-3">
              <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-violet-100 text-violet-700">
                <GraduationCap className="h-5 w-5" />
              </div>
              <div>
                <h2 className="font-bold text-slate-900">
                  Student distribution
                </h2>
                <p className="mt-0.5 text-xs text-slate-500">
                  Illustrative semester breakdown
                </p>
              </div>
            </div>

            <div className="mt-6 flex items-center gap-5">
              <div
                className="relative h-36 w-36 shrink-0 rounded-full"
                style={{
                  background:
                    'conic-gradient(#3b82f6 0% 19%, #8b5cf6 19% 33%, #06b6d4 33% 55%, #f59e0b 55% 71%, #10b981 71% 89%, #fb7185 89% 100%)',
                }}
              >
                <div className="absolute inset-4 flex flex-col items-center justify-center rounded-full bg-white">
                  <span className="text-2xl font-bold text-slate-900">
                    100%
                  </span>
                  <span className="text-[10px] text-slate-500">
                    Sample split
                  </span>
                </div>
              </div>

              <div className="min-w-0 flex-1 space-y-3">
                {departmentData.map((item) => (
                  <div key={item.name}>
                    <div className="mb-1 flex items-center justify-between gap-2">
                      <div className="flex min-w-0 items-center gap-2">
                        <span className={`h-2.5 w-2.5 shrink-0 rounded-sm ${item.color}`} />
                        <span className="truncate text-xs text-slate-600">
                          {item.name}
                        </span>
                      </div>
                      <span className="text-xs font-semibold text-slate-800">
                        {item.value}%
                      </span>
                    </div>
                    <div className="h-1.5 overflow-hidden rounded-full bg-slate-100">
                      <div
                        className={`h-full rounded-full ${item.color}`}
                        style={{ width: `${item.value * 4}%` }}
                      />
                    </div>
                  </div>
                ))}
              </div>
            </div>

            <div className="mt-6 rounded-xl border border-violet-100 bg-violet-50 p-3">
              <p className="text-xs leading-5 text-violet-800">
                Distribution percentages are illustrative and do not represent
                actual student enrolment.
              </p>
            </div>
          </article>
        </section>

        {/* Quick actions */}
        <section>
          <div className="mb-4 flex flex-wrap items-end justify-between gap-3">
            <div>
              <h2 className="text-lg font-bold text-slate-900">
                Quick access
              </h2>
              <p className="mt-1 text-sm text-slate-500">
                Jump directly to the tools you use most
              </p>
            </div>

            <div className="relative w-full sm:w-64">
              <Search className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
              <input
                value={search}
                onChange={(event) => setSearch(event.target.value)}
                placeholder="Find a module..."
                className="h-10 w-full rounded-lg border border-slate-200 bg-white pl-9 pr-3 text-sm outline-none focus:border-blue-400"
              />
            </div>
          </div>

          <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
            {filteredLinks.map((link) => {
              const Icon = link.icon;

              return (
                <button
                  key={link.id}
                  type="button"
                  onClick={() => onNavigate(link.id)}
                  className={`group flex items-center gap-3 rounded-xl border border-slate-200 bg-white p-4 text-left shadow-sm transition hover:-translate-y-0.5 hover:shadow-md ${link.hover}`}
                >
                  <div className={`flex h-11 w-11 shrink-0 items-center justify-center rounded-xl ${link.color}`}>
                    <Icon className="h-5 w-5" />
                  </div>
                  <div className="min-w-0 flex-1">
                    <p className="truncate text-sm font-semibold text-slate-800">
                      {link.title}
                    </p>
                    <p className="mt-1 text-xs leading-4 text-slate-500">
                      {link.description}
                    </p>
                  </div>
                  <ChevronRight className="h-4 w-4 shrink-0 text-slate-400 transition group-hover:translate-x-0.5" />
                </button>
              );
            })}

            {filteredLinks.length === 0 && (
              <div className="rounded-xl border border-dashed border-slate-300 bg-white p-8 text-center sm:col-span-2 lg:col-span-4">
                <Search className="mx-auto h-7 w-7 text-slate-300" />
                <p className="mt-2 text-sm font-semibold text-slate-700">
                  No modules found
                </p>
                <button
                  type="button"
                  onClick={() => setSearch('')}
                  className="mt-2 text-xs font-semibold text-blue-700 hover:underline"
                >
                  Clear search
                </button>
              </div>
            )}
          </div>
        </section>

        {/* Management overview */}
        <section className="grid gap-5 lg:grid-cols-5">
          <article className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6 lg:col-span-3">
            <div className="flex items-center justify-between gap-3">
              <div>
                <h2 className="font-bold text-slate-900">
                  Management workspace
                </h2>
                <p className="mt-1 text-sm text-slate-500">
                  Continue working across portal modules
                </p>
              </div>
              <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-indigo-100 text-indigo-700">
                <ClipboardList className="h-5 w-5" />
              </div>
            </div>

            <div className="mt-5 space-y-3">
              {[
                {
                  title: 'Academic terms & rollover',
                  description: 'Review academic sessions and rollover tools',
                  id: 'academic-terms',
                  icon: CalendarDays,
                  color: 'text-indigo-700 bg-indigo-50',
                },
                {
                  title: 'Content management',
                  description: 'Organise notes and learning resources',
                  id: 'content-management',
                  icon: BookOpen,
                  color: 'text-emerald-700 bg-emerald-50',
                },
                {
                  title: 'CR role management',
                  description: 'Review class representative assignments',
                  id: 'cr-management',
                  icon: ShieldCheck,
                  color: 'text-amber-700 bg-amber-50',
                },
              ].map((item) => {
                const Icon = item.icon;

                return (
                  <button
                    key={item.id}
                    type="button"
                    onClick={() => onNavigate(item.id)}
                    className="flex w-full items-center gap-3 rounded-xl border border-slate-100 p-3 text-left transition hover:border-slate-200 hover:bg-slate-50"
                  >
                    <div className={`flex h-10 w-10 shrink-0 items-center justify-center rounded-lg ${item.color}`}>
                      <Icon className="h-5 w-5" />
                    </div>
                    <div className="min-w-0 flex-1">
                      <p className="text-sm font-semibold text-slate-800">
                        {item.title}
                      </p>
                      <p className="mt-1 text-xs text-slate-500">
                        {item.description}
                      </p>
                    </div>
                    <ArrowRight className="h-4 w-4 text-slate-400" />
                  </button>
                );
              })}
            </div>
          </article>

          <article className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6 lg:col-span-2">
            <div className="flex items-center justify-between gap-3">
              <div>
                <h2 className="font-bold text-slate-900">
                  Portal activity
                </h2>
                <p className="mt-1 text-sm text-slate-500">
                  Module shortcuts and status
                </p>
              </div>
              <Activity className="h-5 w-5 text-blue-600" />
            </div>

            <div className="mt-5 space-y-4">
              {activities.map((activity) => {
                const Icon = activity.icon;

                return (
                  <div key={activity.title} className="flex gap-3">
                    <div className={`flex h-10 w-10 shrink-0 items-center justify-center rounded-xl ${activity.color}`}>
                      <Icon className="h-4 w-4" />
                    </div>
                    <div className="min-w-0 flex-1">
                      <p className="text-sm font-semibold text-slate-800">
                        {activity.title}
                      </p>
                      <p className="mt-1 text-xs text-slate-500">
                        {activity.description}
                      </p>
                      <p className="mt-1 text-[11px] text-slate-400">
                        {activity.time}
                      </p>
                    </div>
                    <CheckCircle2 className="mt-1 h-4 w-4 shrink-0 text-emerald-500" />
                  </div>
                );
              })}
            </div>

            <div className="mt-5 rounded-xl bg-gradient-to-r from-blue-50 to-violet-50 p-4">
              <div className="flex items-start gap-3">
                <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg bg-white text-violet-700 shadow-sm">
                  <Clock3 className="h-4 w-4" />
                </div>
                <div>
                  <p className="text-sm font-semibold text-slate-800">
                    Your workspace, organised
                  </p>
                  <p className="mt-1 text-xs leading-5 text-slate-500">
                    Open any module from Quick Access to continue.
                    Activity labels are examples, not a live audit log.
                  </p>
                </div>
              </div>
            </div>
          </article>
        </section>

        {/* Footer */}
        <footer className="flex flex-col justify-between gap-2 border-t border-slate-200 py-5 text-xs text-slate-400 sm:flex-row sm:items-center">
          <p>MyGPM · Government Polytechnic Mumbai</p>
          <p>Staff Administration Portal · UI Preview</p>
        </footer>
      </div>
    </div>
  );
}
