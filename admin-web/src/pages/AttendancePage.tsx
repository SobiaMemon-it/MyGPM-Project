
import { useMemo, useState, type FormEvent } from 'react';
import {
  CalendarDays,
  Users,
  UserCheck,
  UserX,
  Clock,
  TrendingUp,
  TrendingDown,
  Search,
  Download,
  Check,
  X,
  AlertTriangle,
  ClipboardCheck,
  ChevronDown,
  BarChart3,
  CalendarCheck,
  Filter,
  Eye,
  RotateCcw,
  BookOpen,
  CheckCircle2,
  CircleAlert,
  FileSpreadsheet,
  ArrowUpRight,
  ShieldCheck,
  Sparkles,
} from 'lucide-react';

type AttendanceStatus = 'Present' | 'Absent' | 'Late' | 'Not Marked';

type AttendanceRecord = {
  id: string;
  name: string;
  enrollment: string;
  roll: string;
  semester: string;
  division: string;
  shift: string;
  present: number;
  total: number;
  today: AttendanceStatus;
};

const initialRecords: AttendanceRecord[] = [
  { id: '1', name: 'Aarav Sharma', enrollment: 'EN25IT001', roll: 'IT501', semester: 'Semester 5', division: 'A', shift: 'First Shift', present: 43, total: 48, today: 'Present' },
  { id: '2', name: 'Ananya Patel', enrollment: 'EN25IT002', roll: 'IT502', semester: 'Semester 5', division: 'A', shift: 'Second Shift', present: 39, total: 48, today: 'Present' },
  { id: '3', name: 'Rohan Mehta', enrollment: 'EN25IT003', roll: 'IT503', semester: 'Semester 5', division: 'B', shift: 'First Shift', present: 28, total: 48, today: 'Absent' },
  { id: '4', name: 'Priya Desai', enrollment: 'EN25IT004', roll: 'IT504', semester: 'Semester 4', division: 'A', shift: 'Second Shift', present: 34, total: 48, today: 'Late' },
  { id: '5', name: 'Sara Khan', enrollment: 'EN25IT005', roll: 'IT505', semester: 'Semester 4', division: 'B', shift: 'First Shift', present: 25, total: 48, today: 'Absent' },
  { id: '6', name: 'Ishaan Verma', enrollment: 'EN25IT006', roll: 'IT506', semester: 'Semester 6', division: 'A', shift: 'First Shift', present: 45, total: 48, today: 'Present' },
  { id: '7', name: 'Meera Joshi', enrollment: 'EN25IT007', roll: 'IT507', semester: 'Semester 3', division: 'A', shift: 'Second Shift', present: 40, total: 48, today: 'Present' },
  { id: '8', name: 'Kabir Shaikh', enrollment: 'EN25IT008', roll: 'IT508', semester: 'Semester 2', division: 'B', shift: 'First Shift', present: 30, total: 48, today: 'Not Marked' },
  { id: '9', name: 'Zoya Merchant', enrollment: 'EN25IT009', roll: 'IT509', semester: 'Semester 5', division: 'A', shift: 'First Shift', present: 32, total: 48, today: 'Present' },
  { id: '10', name: 'Dev Shah', enrollment: 'EN25IT010', roll: 'IT510', semester: 'Semester 5', division: 'B', shift: 'Second Shift', present: 20, total: 48, today: 'Absent' },
];

const semesters = [
  'All Semesters',
  'Semester 1',
  'Semester 2',
  'Semester 3',
  'Semester 4',
  'Semester 5',
  'Semester 6',
];

const statusStyles: Record<AttendanceStatus, string> = {
  Present: 'bg-emerald-50 text-emerald-700 ring-emerald-200',
  Absent: 'bg-rose-50 text-rose-700 ring-rose-200',
  Late: 'bg-amber-50 text-amber-700 ring-amber-200',
  'Not Marked': 'bg-slate-100 text-slate-600 ring-slate-200',
};

function percentage(record: AttendanceRecord) {
  return record.total ? Math.round((record.present / record.total) * 100) : 0;
}

function exportCSV(records: AttendanceRecord[]) {
  const rows = [
    ['Name', 'Enrollment', 'Roll Number', 'Semester', 'Present Sessions', 'Total Sessions', 'Attendance %', 'Today'],
    ...records.map((record) => [
      record.name,
      record.enrollment,
      record.roll,
      record.semester,
      String(record.present),
      String(record.total),
      `${percentage(record)}%`,
      record.today,
    ]),
  ];

  const csv = rows
    .map((row) => row.map((value) => `"${value.replace(/"/g, '""')}"`).join(','))
    .join('\r\n');

  const url = URL.createObjectURL(
    new Blob(['\uFEFF' + csv], { type: 'text/csv;charset=utf-8;' })
  );
  const link = document.createElement('a');
  link.href = url;
  link.download = 'mygpm-attendance-preview.csv';
  link.click();
  URL.revokeObjectURL(url);
}

export function AttendancePage() {
  const [records, setRecords] = useState<AttendanceRecord[]>(initialRecords);
  const [search, setSearch] = useState('');
  const [semester, setSemester] = useState('All Semesters');
  const [shift, setShift] = useState('All Shifts');
  const [view, setView] = useState<'all' | 'defaulters' | 'present' | 'absent'>('all');
  const [threshold, setThreshold] = useState(75);
  const [showFilters, setShowFilters] = useState(false);
  const [selectedDate, setSelectedDate] = useState(
    new Date().toLocaleDateString('en-CA')
  );
  const [selectedStudent, setSelectedStudent] = useState<AttendanceRecord | null>(null);
  const [message, setMessage] = useState('');
  const [messageType, setMessageType] = useState<'success' | 'error' | 'info'>('info');
  const [activeModal, setActiveModal] = useState<'details' | 'mark' | null>(null);
  const [markStatus, setMarkStatus] = useState<AttendanceStatus>('Present');
  const [markAllStatus, setMarkAllStatus] = useState<AttendanceStatus>('Present');
  const [showMarkAll, setShowMarkAll] = useState(false);
  const [markedDates, setMarkedDates] = useState<string[]>([]);

  const presentToday = records.filter((record) => record.today === 'Present').length;
  const absentToday = records.filter((record) => record.today === 'Absent').length;
  const lateToday = records.filter((record) => record.today === 'Late').length;
  const unmarkedToday = records.filter((record) => record.today === 'Not Marked').length;
  const defaulterCount = records.filter((record) => percentage(record) < threshold).length;
  const averageAttendance = records.length
    ? Math.round(records.reduce((sum, record) => sum + percentage(record), 0) / records.length)
    : 0;
  const markedCount = records.length - unmarkedToday;
  const attendanceRateToday = markedCount
    ? Math.round((presentToday / markedCount) * 100)
    : 0;

  const filteredRecords = useMemo(() => {
    const query = search.trim().toLowerCase();

    return records.filter((record) => {
      const matchesSearch = [
        record.name,
        record.enrollment,
        record.roll,
      ].some((value) => value.toLowerCase().includes(query));

      const matchesSemester =
        semester === 'All Semesters' || record.semester === semester;
      const matchesShift = shift === 'All Shifts' || record.shift === shift;

      const matchesView =
        view === 'all' ||
        (view === 'defaulters' && percentage(record) < threshold) ||
        (view === 'present' && record.today === 'Present') ||
        (view === 'absent' && record.today === 'Absent');

      return matchesSearch && matchesSemester && matchesShift && matchesView;
    });
  }, [records, search, semester, shift, view, threshold]);

  function notify(text: string, type: 'success' | 'error' | 'info' = 'info') {
    setMessage(text);
    setMessageType(type);
  }

  function updateStudentStatus(id: string, status: AttendanceStatus) {
    setRecords((current) =>
      current.map((record) => {
        if (record.id !== id) return record;

        const wasPresent = record.today === 'Present' || record.today === 'Late';
        const willBePresent = status === 'Present' || status === 'Late';
        let present = record.present;

        if (wasPresent && !willBePresent) present = Math.max(0, present - 1);
        if (!wasPresent && willBePresent) present = Math.min(record.total, present + 1);

        return { ...record, today: status, present };
      })
    );

    setMarkedDates((current) =>
      current.includes(selectedDate) ? current : [...current, selectedDate]
    );
    notify(`${status} status applied to the local preview for ${selectedDate}.`, 'success');
  }

  function markAll() {
    setRecords((current) =>
      current.map((record) => {
        const wasPresent = record.today === 'Present' || record.today === 'Late';
        const willBePresent = markAllStatus === 'Present' || markAllStatus === 'Late';
        let present = record.present;

        if (wasPresent && !willBePresent) present = Math.max(0, present - 1);
        if (!wasPresent && willBePresent) present = Math.min(record.total, present + 1);

        return { ...record, today: markAllStatus, present };
      })
    );

    setMarkedDates((current) =>
      current.includes(selectedDate) ? current : [...current, selectedDate]
    );
    setShowMarkAll(false);
    notify(`All sample records marked ${markAllStatus}.`, 'success');
  }

  function resetDemo() {
    if (!window.confirm('Reset attendance changes and restore the original sample data?')) return;
    setRecords(initialRecords);
    setMarkedDates([]);
    setView('all');
    setSearch('');
    setSemester('All Semesters');
    setShift('All Shifts');
    setThreshold(75);
    notify('Attendance preview reset to sample data.', 'success');
  }

  const stats = [
    {
      title: 'Average Attendance',
      value: `${averageAttendance}%`,
      subtitle: 'Across all sample students',
      icon: TrendingUp,
      style: 'bg-blue-100 text-blue-700',
      background: 'from-blue-50 to-white',
      border: 'border-blue-100',
      bar: 'bg-blue-500',
      progress: averageAttendance,
    },
    {
      title: 'Present Today',
      value: presentToday,
      subtitle: `${attendanceRateToday}% of marked records`,
      icon: UserCheck,
      style: 'bg-emerald-100 text-emerald-700',
      background: 'from-emerald-50 to-white',
      border: 'border-emerald-100',
      bar: 'bg-emerald-500',
      progress: records.length ? (presentToday / records.length) * 100 : 0,
    },
    {
      title: 'Absent Today',
      value: absentToday,
      subtitle: 'Requires review',
      icon: UserX,
      style: 'bg-rose-100 text-rose-700',
      background: 'from-rose-50 to-white',
      border: 'border-rose-100',
      bar: 'bg-rose-500',
      progress: records.length ? (absentToday / records.length) * 100 : 0,
    },
    {
      title: 'Defaulters',
      value: defaulterCount,
      subtitle: `Below ${threshold}% attendance`,
      icon: AlertTriangle,
      style: 'bg-amber-100 text-amber-700',
      background: 'from-amber-50 to-white',
      border: 'border-amber-100',
      bar: 'bg-amber-500',
      progress: records.length ? (defaulterCount / records.length) * 100 : 0,
    },
  ];

  return (
    <div className="min-h-screen bg-[#f5f7fc] px-4 py-6 sm:px-6 lg:px-8">
      <div className="mx-auto max-w-[1500px] space-y-6">

        {/* Header */}
        <header className="flex flex-col justify-between gap-4 lg:flex-row lg:items-end">
          <div>
            <p className="text-sm font-semibold text-indigo-700">Academic Operations</p>
            <h1 className="mt-1 text-3xl font-bold tracking-tight text-slate-900">
              Attendance & Defaulters
            </h1>
            <p className="mt-2 max-w-2xl text-sm leading-6 text-slate-500">
              Monitor attendance, spot low-attendance students and manage daily registers.
            </p>
          </div>

          <div className="flex flex-wrap gap-2">
            <button
              type="button"
              onClick={() => exportCSV(filteredRecords)}
              className="inline-flex items-center gap-2 rounded-lg border border-slate-200 bg-white px-4 py-2.5 text-sm font-semibold text-slate-700 hover:bg-slate-50"
            >
              <Download className="h-4 w-4" />
              Export Report
            </button>
            <button
              type="button"
              onClick={() => setShowMarkAll(true)}
              className="inline-flex items-center gap-2 rounded-lg bg-indigo-700 px-4 py-2.5 text-sm font-semibold text-white shadow-sm hover:bg-indigo-800"
            >
              <ClipboardCheck className="h-4 w-4" />
              Mark Attendance
            </button>
          </div>
        </header>

        <div className="flex items-start gap-3 rounded-xl border border-indigo-200 bg-indigo-50 px-4 py-3.5 text-sm text-indigo-900">
          <Sparkles className="mt-0.5 h-5 w-5 shrink-0" />
          <div>
            <p className="font-semibold">Interactive attendance preview</p>
            <p className="mt-0.5 leading-5 text-indigo-800">
              All names and figures are sample data. Attendance changes are temporary and are not saved
              to the live database. Verify the official attendance policy before acting on defaulter alerts.
            </p>
          </div>
        </div>

        {message && (
          <div
            role="status"
            className={`flex items-start justify-between gap-3 rounded-xl border px-4 py-3 text-sm ${
              messageType === 'error'
                ? 'border-rose-200 bg-rose-50 text-rose-800'
                : messageType === 'success'
                  ? 'border-emerald-200 bg-emerald-50 text-emerald-800'
                  : 'border-blue-200 bg-blue-50 text-blue-800'
            }`}
          >
            <span>{message}</span>
            <button type="button" onClick={() => setMessage('')} aria-label="Dismiss message">
              <X className="h-4 w-4" />
            </button>
          </div>
        )}

        {/* KPI cards */}
        <section className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
          {stats.map((stat) => {
            const Icon = stat.icon;

            return (
              <button
                type="button"
                key={stat.title}
                onClick={() => {
                  if (stat.title === 'Defaulters') setView('defaulters');
                  else if (stat.title === 'Present Today') setView('present');
                  else if (stat.title === 'Absent Today') setView('absent');
                  else setView('all');
                }}
                className={`rounded-2xl border bg-gradient-to-br ${stat.background} ${stat.border} p-5 text-left shadow-sm transition hover:-translate-y-0.5 hover:shadow-md`}
              >
                <div className="flex items-start justify-between gap-3">
                  <div className={`flex h-11 w-11 items-center justify-center rounded-xl ${stat.style}`}>
                    <Icon className="h-5 w-5" />
                  </div>
                  <ArrowUpRight className="h-4 w-4 text-slate-400" />
                </div>
                <p className="mt-4 text-sm font-medium text-slate-500">{stat.title}</p>
                <p className="mt-1 text-3xl font-bold text-slate-900">{stat.value}</p>
                <p className="mt-1 text-xs text-slate-500">{stat.subtitle}</p>
                <div className="mt-4 h-1.5 overflow-hidden rounded-full bg-slate-200/70">
                  <div className={`h-full rounded-full ${stat.bar}`} style={{ width: `${stat.progress}%` }} />
                </div>
                <p className="mt-2 text-[11px] font-semibold text-slate-500">Click to view records</p>
              </button>
            );
          })}
        </section>

        {/* Analytics */}
        <section className="grid gap-5 xl:grid-cols-5">
          <article className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6 xl:col-span-3">
            <div className="flex flex-col justify-between gap-3 sm:flex-row sm:items-center">
              <div className="flex items-center gap-3">
                <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-violet-100 text-violet-700">
                  <BarChart3 className="h-5 w-5" />
                </div>
                <div>
                  <h2 className="font-bold text-slate-900">Attendance by semester</h2>
                  <p className="mt-1 text-xs text-slate-500">Average percentage from sample records</p>
                </div>
              </div>
              <span className="rounded-full bg-violet-50 px-3 py-1.5 text-xs font-semibold text-violet-700">
                Threshold: {threshold}%
              </span>
            </div>

            <div className="mt-6 space-y-4">
              {semesters.slice(1).map((item, index) => {
                const group = records.filter((record) => record.semester === item);
                const average = group.length
                  ? Math.round(group.reduce((sum, record) => sum + percentage(record), 0) / group.length)
                  : 0;
                const color = ['#3b82f6', '#8b5cf6', '#06b6d4', '#f59e0b', '#10b981', '#f43f5e'][index];

                return (
                  <button
                    key={item}
                    type="button"
                    onClick={() => {
                      setSemester(item);
                      setView('all');
                    }}
                    className="group w-full text-left"
                  >
                    <div className="mb-1.5 flex items-center justify-between gap-3">
                      <span className="text-xs font-medium text-slate-600 group-hover:text-indigo-700">{item}</span>
                      <span className={`text-xs font-bold ${average < threshold ? 'text-rose-600' : 'text-slate-800'}`}>
                        {group.length ? `${average}%` : 'No records'}
                      </span>
                    </div>
                    <div className="h-3 overflow-hidden rounded-full bg-slate-100">
                      <div
                        className="h-full rounded-full transition-all duration-500"
                        style={{ width: `${average}%`, backgroundColor: color }}
                      />
                    </div>
                  </button>
                );
              })}
            </div>
            <p className="mt-5 text-xs text-slate-400">Click a bar to filter the attendance register.</p>
          </article>

          <article className="overflow-hidden rounded-2xl bg-gradient-to-br from-[#173b89] via-[#365bd0] to-[#7753cf] p-6 text-white shadow-lg shadow-indigo-200/50 xl:col-span-2">
            <div className="flex items-center gap-3">
              <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-white/15">
                <ShieldCheck className="h-5 w-5" />
              </div>
              <div>
                <h2 className="font-bold">Defaulter monitoring</h2>
                <p className="mt-1 text-xs text-indigo-100">Customise the alert threshold</p>
              </div>
            </div>

            <div className="mt-7 flex items-end justify-between gap-4">
              <div>
                <p className="text-sm text-indigo-100">Students below threshold</p>
                <p className="mt-1 text-4xl font-bold">{defaulterCount}</p>
              </div>
              <div className="rounded-xl bg-white/15 p-3">
                <AlertTriangle className="h-7 w-7" />
              </div>
            </div>

            <label className="mt-7 block text-sm font-semibold">
              Attendance threshold
              <div className="mt-3 flex items-center gap-3">
                <input
                  type="range"
                  min={50}
                  max={90}
                  step={5}
                  value={threshold}
                  onChange={(event) => setThreshold(Number(event.target.value))}
                  className="w-full accent-white"
                />
                <span className="min-w-12 rounded-lg bg-white px-2 py-1.5 text-center text-sm font-bold text-indigo-800">
                  {threshold}%
                </span>
              </div>
            </label>

            <div className="mt-5 rounded-xl border border-white/15 bg-white/10 p-4">
              <p className="text-sm font-semibold">Attendance review</p>
              <p className="mt-1 text-xs leading-5 text-indigo-100">
                Changing this threshold immediately recalculates the sample defaulter list.
                This is an illustrative setting, not an official college rule.
              </p>
            </div>

            <button
              type="button"
              onClick={() => {
                setView('defaulters');
                setSemester('All Semesters');
              }}
              className="mt-5 flex w-full items-center justify-between rounded-xl bg-white px-4 py-3 text-sm font-bold text-indigo-800 transition hover:bg-indigo-50"
            >
              View defaulter list
              <ArrowUpRight className="h-4 w-4" />
            </button>
          </article>
        </section>

        {/* Today's attendance status */}
        <section className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
          {[
            { label: 'Present', count: presentToday, color: 'bg-emerald-500', icon: CheckCircle2 },
            { label: 'Absent', count: absentToday, color: 'bg-rose-500', icon: UserX },
            { label: 'Late', count: lateToday, color: 'bg-amber-500', icon: Clock },
            { label: 'Not Marked', count: unmarkedToday, color: 'bg-slate-400', icon: CircleAlert },
          ].map((item) => {
            const Icon = item.icon;
            return (
              <article key={item.label} className="flex items-center gap-4 rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
                <div className={`flex h-11 w-11 items-center justify-center rounded-xl ${item.color} text-white`}>
                  <Icon className="h-5 w-5" />
                </div>
                <div>
                  <p className="text-sm text-slate-500">{item.label}</p>
                  <p className="mt-0.5 text-2xl font-bold text-slate-900">{item.count}</p>
                </div>
                <div className="ml-auto text-xs text-slate-400">
                  {records.length ? Math.round((item.count / records.length) * 100) : 0}%
                </div>
              </article>
            );
          })}
        </section>

        {/* Register */}
        <section className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm">
          <div className="border-b border-slate-100 p-5 sm:p-6">
            <div className="flex flex-col justify-between gap-4 lg:flex-row lg:items-center">
              <div>
                <h2 className="text-lg font-bold text-slate-900">Attendance register</h2>
                <p className="mt-1 text-sm text-slate-500">Inspect attendance and update today's sample status.</p>
              </div>
              <div className="flex flex-wrap gap-2">
                <button
                  type="button"
                  onClick={() => setShowFilters((current) => !current)}
                  className={`inline-flex items-center gap-2 rounded-lg border px-3 py-2.5 text-sm font-medium ${showFilters ? 'border-indigo-300 bg-indigo-50 text-indigo-700' : 'border-slate-200 text-slate-600 hover:bg-slate-50'}`}
                >
                  <Filter className="h-4 w-4" />
                  Filters
                  <ChevronDown className={`h-4 w-4 transition ${showFilters ? 'rotate-180' : ''}`} />
                </button>
                <button
                  type="button"
                  onClick={() => exportCSV(filteredRecords)}
                  className="inline-flex items-center gap-2 rounded-lg border border-slate-200 px-3 py-2.5 text-sm font-medium text-slate-600 hover:bg-slate-50"
                >
                  <FileSpreadsheet className="h-4 w-4" />
                  Export CSV
                </button>
              </div>
            </div>

            <div className="mt-5 grid gap-3 lg:grid-cols-[1fr_auto]">
              <div className="relative">
                <Search className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
                <input
                  value={search}
                  onChange={(event) => setSearch(event.target.value)}
                  placeholder="Search student, enrollment or roll number..."
                  className="h-11 w-full rounded-lg border border-slate-200 pl-10 pr-3 text-sm outline-none focus:border-indigo-400"
                />
              </div>
              <label className="flex items-center gap-3 rounded-lg border border-slate-200 px-3 py-2 text-xs font-semibold text-slate-600">
                <CalendarDays className="h-4 w-4 text-indigo-600" />
                <span>Session date</span>
                <input
                  type="date"
                  value={selectedDate}
                  onChange={(event) => setSelectedDate(event.target.value)}
                  className="min-w-0 bg-transparent text-sm font-medium text-slate-800 outline-none"
                />
              </label>
            </div>

            <div className="mt-4 flex flex-wrap gap-2">
              {[
                { label: 'All Records', value: 'all' },
                { label: 'Defaulters', value: 'defaulters' },
                { label: 'Present', value: 'present' },
                { label: 'Absent', value: 'absent' },
              ].map((item) => (
                <button
                  key={item.value}
                  type="button"
                  onClick={() => setView(item.value as typeof view)}
                  className={`rounded-full px-4 py-2 text-xs font-semibold transition ${view === item.value ? 'bg-indigo-700 text-white shadow-sm' : 'bg-slate-100 text-slate-600 hover:bg-slate-200'}`}
                >
                  {item.label}
                </button>
              ))}
              {view !== 'all' && (
                <button
                  type="button"
                  onClick={() => setView('all')}
                  className="rounded-full px-3 py-2 text-xs font-semibold text-indigo-700 hover:bg-indigo-50"
                >
                  Clear view
                </button>
              )}
            </div>

            {showFilters && (
              <div className="mt-4 grid gap-3 rounded-xl bg-slate-50 p-4 sm:grid-cols-2">
                <label className="text-xs font-semibold text-slate-600">
                  Semester
                  <select
                    value={semester}
                    onChange={(event) => setSemester(event.target.value)}
                    className="mt-2 h-10 w-full rounded-lg border border-slate-200 bg-white px-3 text-sm font-normal"
                  >
                    {semesters.map((item) => <option key={item}>{item}</option>)}
                  </select>
                </label>
                <label className="text-xs font-semibold text-slate-600">
                  Shift
                  <select
                    value={shift}
                    onChange={(event) => setShift(event.target.value)}
                    className="mt-2 h-10 w-full rounded-lg border border-slate-200 bg-white px-3 text-sm font-normal"
                  >
                    <option>All Shifts</option>
                    <option>First Shift</option>
                    <option>Second Shift</option>
                  </select>
                </label>
                <button
                  type="button"
                  onClick={() => {
                    setSearch('');
                    setSemester('All Semesters');
                    setShift('All Shifts');
                    setView('all');
                  }}
                  className="text-left text-xs font-semibold text-indigo-700 hover:underline sm:col-span-2"
                >
                  Clear all filters
                </button>
              </div>
            )}

            {markedDates.includes(selectedDate) && (
              <div className="mt-4 flex items-center gap-2 rounded-lg border border-emerald-200 bg-emerald-50 px-3 py-2 text-xs text-emerald-800">
                <CheckCircle2 className="h-4 w-4" />
                Attendance changes have been made for this date in the local preview.
              </div>
            )}
          </div>

          <div className="overflow-x-auto">
            <table className="w-full min-w-[1050px] text-left text-sm">
              <thead className="bg-slate-50 text-xs uppercase tracking-wide text-slate-500">
                <tr>
                  <th className="px-5 py-4 font-semibold">Student</th>
                  <th className="px-4 py-4 font-semibold">Semester</th>
                  <th className="px-4 py-4 font-semibold">Attendance</th>
                  <th className="px-4 py-4 font-semibold">Percentage</th>
                  <th className="px-4 py-4 font-semibold">Today's Status</th>
                  <th className="px-5 py-4 text-right font-semibold">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {filteredRecords.map((record, index) => {
                  const rate = percentage(record);
                  const isDefaulter = rate < threshold;

                  return (
                    <tr key={record.id} className="transition hover:bg-indigo-50/30">
                      <td className="px-5 py-4">
                        <div className="flex items-center gap-3">
                          <div className={`flex h-10 w-10 shrink-0 items-center justify-center rounded-xl text-sm font-bold ${['bg-blue-100 text-blue-700', 'bg-violet-100 text-violet-700', 'bg-emerald-100 text-emerald-700', 'bg-amber-100 text-amber-700'][index % 4]}`}>
                            {record.name.split(' ').map((part) => part[0]).join('').slice(0, 2)}
                          </div>
                          <div>
                            <p className="font-semibold text-slate-800">{record.name}</p>
                            <p className="mt-1 text-xs text-slate-500">{record.enrollment} · {record.roll}</p>
                          </div>
                        </div>
                      </td>
                      <td className="px-4 py-4 text-slate-600">
                        <p>{record.semester}</p>
                        <p className="mt-1 text-xs text-slate-400">{record.shift}</p>
                      </td>
                      <td className="px-4 py-4">
                        <p className="font-semibold text-slate-800">{record.present} / {record.total}</p>
                        <div className="mt-2 h-1.5 w-28 overflow-hidden rounded-full bg-slate-100">
                          <div
                            className={`h-full rounded-full ${rate < threshold ? 'bg-rose-500' : rate < threshold + 10 ? 'bg-amber-500' : 'bg-emerald-500'}`}
                            style={{ width: `${rate}%` }}
                          />
                        </div>
                      </td>
                      <td className="px-4 py-4">
                        <span className={`font-bold ${isDefaulter ? 'text-rose-600' : 'text-emerald-700'}`}>{rate}%</span>
                        {isDefaulter && (
                          <p className="mt-1 text-[10px] font-semibold text-rose-500">Below threshold</p>
                        )}
                      </td>
                      <td className="px-4 py-4">
                        <span className={`rounded-full px-2.5 py-1.5 text-xs font-semibold ring-1 ring-inset ${statusStyles[record.today]}`}>
                          {record.today}
                        </span>
                      </td>
                      <td className="px-5 py-4">
                        <div className="flex justify-end gap-1">
                          <button
                            type="button"
                            title="View details"
                            onClick={() => {
                              setSelectedStudent(record);
                              setActiveModal('details');
                            }}
                            className="rounded-lg p-2 text-slate-500 hover:bg-blue-50 hover:text-blue-700"
                          >
                            <Eye className="h-4 w-4" />
                          </button>
                          <button
                            type="button"
                            title="Mark present"
                            onClick={() => updateStudentStatus(record.id, 'Present')}
                            className="rounded-lg p-2 text-emerald-600 hover:bg-emerald-50"
                          >
                            <Check className="h-4 w-4" />
                          </button>
                          <button
                            type="button"
                            title="Mark absent"
                            onClick={() => updateStudentStatus(record.id, 'Absent')}
                            className="rounded-lg p-2 text-rose-600 hover:bg-rose-50"
                          >
                            <X className="h-4 w-4" />
                          </button>
                          <button
                            type="button"
                            title="Mark late"
                            onClick={() => updateStudentStatus(record.id, 'Late')}
                            className="rounded-lg p-2 text-amber-600 hover:bg-amber-50"
                          >
                            <Clock className="h-4 w-4" />
                          </button>
                        </div>
                      </td>
                    </tr>
                  );
                })}

                {filteredRecords.length === 0 && (
                  <tr>
                    <td colSpan={6} className="px-5 py-14 text-center">
                      <Search className="mx-auto h-9 w-9 text-slate-300" />
                      <p className="mt-3 font-semibold text-slate-700">No attendance records found</p>
                      <p className="mt-1 text-sm text-slate-500">Try another search or clear the filters.</p>
                      <button
                        type="button"
                        onClick={() => {
                          setSearch('');
                          setSemester('All Semesters');
                          setShift('All Shifts');
                          setView('all');
                        }}
                        className="mt-3 text-sm font-semibold text-indigo-700 hover:underline"
                      >
                        Clear filters
                      </button>
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>

          <div className="flex flex-col justify-between gap-2 border-t border-slate-100 bg-slate-50/70 px-5 py-4 text-xs text-slate-500 sm:flex-row sm:items-center">
            <span>Preview only · No official attendance records changed</span>
            <span>{filteredRecords.length} matching record(s)</span>
          </div>
        </section>

        {/* Quick actions */}
        <section className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
          {[
            { title: 'Review Defaulters', text: 'Find students below the selected attendance threshold.', icon: AlertTriangle, color: 'bg-rose-100 text-rose-700', action: () => setView('defaulters') },
            { title: 'Daily Register', text: 'Mark present, absent or late for individual students.', icon: CalendarCheck, color: 'bg-emerald-100 text-emerald-700', action: () => setShowMarkAll(true) },
            { title: 'Export Report', text: 'Download filtered attendance records as a CSV file.', icon: Download, color: 'bg-blue-100 text-blue-700', action: () => exportCSV(filteredRecords) },
            { title: 'Reset Preview', text: 'Restore the original illustrative attendance data.', icon: RotateCcw, color: 'bg-violet-100 text-violet-700', action: resetDemo },
          ].map((item) => {
            const Icon = item.icon;
            return (
              <button
                type="button"
                key={item.title}
                onClick={item.action}
                className="flex items-start gap-3 rounded-xl border border-slate-200 bg-white p-4 text-left transition hover:-translate-y-0.5 hover:border-indigo-200 hover:shadow-sm"
              >
                <div className={`flex h-10 w-10 shrink-0 items-center justify-center rounded-xl ${item.color}`}>
                  <Icon className="h-5 w-5" />
                </div>
                <div>
                  <h3 className="text-sm font-semibold text-slate-800">{item.title}</h3>
                  <p className="mt-1 text-xs leading-5 text-slate-500">{item.text}</p>
                </div>
              </button>
            );
          })}
        </section>

        <footer className="flex flex-col justify-between gap-2 border-t border-slate-200 py-4 text-xs text-slate-400 sm:flex-row">
          <span>MyGPM · Government Polytechnic Mumbai</span>
          <span>Attendance & Defaulters · UI Preview</span>
        </footer>
      </div>

      {/* Bulk attendance dialog */}
      {showMarkAll && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/40 p-4">
          <div className="w-full max-w-md rounded-2xl bg-white p-6 shadow-2xl">
            <div className="flex items-start justify-between gap-3">
              <div>
                <p className="text-sm font-semibold text-indigo-700">Daily Register</p>
                <h2 className="mt-1 text-xl font-bold text-slate-900">Mark attendance</h2>
                <p className="mt-1 text-sm text-slate-500">{selectedDate}</p>
              </div>
              <button
                type="button"
                onClick={() => setShowMarkAll(false)}
                aria-label="Close attendance dialog"
                className="rounded-lg p-2 text-slate-500 hover:bg-slate-100"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <div className="mt-5 rounded-xl bg-indigo-50 p-4">
              <p className="text-sm font-semibold text-indigo-900">Apply status to all sample students</p>
              <p className="mt-1 text-xs leading-5 text-indigo-700">
                This changes every record in this local preview. Use the individual row actions to
                mark students separately.
              </p>
            </div>

            <label className="mt-5 block text-sm font-medium text-slate-700">
              Attendance status
              <select
                value={markAllStatus}
                onChange={(event) => setMarkAllStatus(event.target.value as AttendanceStatus)}
                className="mt-2 h-11 w-full rounded-lg border border-slate-200 bg-white px-3 text-sm"
              >
                <option>Present</option>
                <option>Absent</option>
                <option>Late</option>
                <option>Not Marked</option>
              </select>
            </label>

            <div className="mt-6 flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setShowMarkAll(false)}
                className="rounded-lg border border-slate-200 px-4 py-2.5 text-sm font-semibold text-slate-600 hover:bg-slate-50"
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={markAll}
                className="rounded-lg bg-indigo-700 px-4 py-2.5 text-sm font-semibold text-white hover:bg-indigo-800"
              >
                Apply to All
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Student attendance details */}
      {activeModal === 'details' && selectedStudent && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/40 p-4">
          <div className="max-h-[90vh] w-full max-w-lg overflow-y-auto rounded-2xl bg-white p-6 shadow-2xl">
            <div className="flex items-start justify-between gap-3">
              <div>
                <p className="text-sm font-semibold text-indigo-700">Attendance Profile</p>
                <h2 className="mt-1 text-xl font-bold text-slate-900">{selectedStudent.name}</h2>
                <p className="mt-1 text-sm text-slate-500">{selectedStudent.enrollment}</p>
              </div>
              <button
                type="button"
                onClick={() => setActiveModal(null)}
                aria-label="Close details"
                className="rounded-lg p-2 text-slate-500 hover:bg-slate-100"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <div className="mt-5 rounded-2xl bg-gradient-to-br from-indigo-700 to-violet-700 p-5 text-white">
              <p className="text-sm text-indigo-100">Overall attendance</p>
              <p className="mt-1 text-4xl font-bold">{percentage(selectedStudent)}%</p>
              <div className="mt-4 h-2 overflow-hidden rounded-full bg-white/20">
                <div className="h-full rounded-full bg-white" style={{ width: `${percentage(selectedStudent)}%` }} />
              </div>
              <p className="mt-2 text-xs text-indigo-100">
                {selectedStudent.present} present sessions out of {selectedStudent.total}
              </p>
            </div>

            <div className="mt-4 grid grid-cols-2 gap-3">
              <div className="rounded-xl bg-emerald-50 p-4">
                <p className="text-xs text-emerald-700">Present sessions</p>
                <p className="mt-1 text-2xl font-bold text-emerald-800">{selectedStudent.present}</p>
              </div>
              <div className="rounded-xl bg-rose-50 p-4">
                <p className="text-xs text-rose-700">Absent sessions*</p>
                <p className="mt-1 text-2xl font-bold text-rose-800">{Math.max(0, selectedStudent.total - selectedStudent.present)}</p>
              </div>
            </div>

            <div className="mt-4 space-y-3">
              <div className="flex justify-between gap-3 rounded-lg bg-slate-50 p-3">
                <span className="text-sm text-slate-500">Semester</span>
                <span className="text-sm font-semibold text-slate-800">{selectedStudent.semester}</span>
              </div>
              <div className="flex justify-between gap-3 rounded-lg bg-slate-50 p-3">
                <span className="text-sm text-slate-500">Shift / Division</span>
                <span className="text-sm font-semibold text-slate-800">{selectedStudent.shift} · {selectedStudent.division}</span>
              </div>
              <div className="flex justify-between gap-3 rounded-lg bg-slate-50 p-3">
                <span className="text-sm text-slate-500">Today's status</span>
                <span className={`rounded-full px-2.5 py-1 text-xs font-semibold ring-1 ring-inset ${statusStyles[selectedStudent.today]}`}>{selectedStudent.today}</span>
              </div>
              <p className="text-xs leading-5 text-slate-400">
                *Calculated from illustrative session totals. These figures are not official student records.
              </p>
            </div>

            <div className="mt-5 flex flex-wrap justify-end gap-2">
              <button
                type="button"
                onClick={() => {
                  updateStudentStatus(selectedStudent.id, 'Present');
                  setActiveModal(null);
                }}
                className="rounded-lg bg-emerald-600 px-3 py-2.5 text-sm font-semibold text-white hover:bg-emerald-700"
              >
                Mark Present
              </button>
              <button
                type="button"
                onClick={() => {
                  updateStudentStatus(selectedStudent.id, 'Absent');
                  setActiveModal(null);
                }}
                className="rounded-lg bg-rose-600 px-3 py-2.5 text-sm font-semibold text-white hover:bg-rose-700"
              >
                Mark Absent
              </button>
              <button
                type="button"
                onClick={() => setActiveModal(null)}
                className="rounded-lg border border-slate-200 px-4 py-2.5 text-sm font-semibold text-slate-600 hover:bg-slate-50"
              >
                Close
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
