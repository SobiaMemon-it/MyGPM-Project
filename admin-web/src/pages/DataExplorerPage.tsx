import { useMemo, useState } from 'react';
import {
  Activity,
  ArrowDownToLine,
  ArrowDownUp,
  ArrowLeft,
  ArrowRight,
  ArrowUpRight,
  BarChart3,
  Check,
  ChevronDown,
  ChevronRight,
  CircleHelp,
  Clock3,
  Code2,
  Database,
  Download,
  Eye,
  FileJson,
  Filter,
  Fingerprint,
  Layers3,
  LockKeyhole,
  RefreshCw,
  Search,
  ShieldCheck,
  Sparkles,
  Table2,
  Users,
  X,
} from 'lucide-react';

type DataRow = Record<string, string | number | boolean>;

type TableInfo = {
  id: string;
  name: string;
  description: string;
  rows: number;
  icon: typeof Database;
  columns: string[];
  data: DataRow[];
};

const studentData: DataRow[] = [
  { id: 'STU-2401', name: 'Aarav Sharma', roll: 101, semester: 5, division: 'A', status: 'Active', attendance: 92 },
  { id: 'STU-2402', name: 'Ananya Patil', roll: 102, semester: 5, division: 'A', status: 'Active', attendance: 86 },
  { id: 'STU-2403', name: 'Rehan Khan', roll: 103, semester: 5, division: 'B', status: 'Active', attendance: 68 },
  { id: 'STU-2404', name: 'Isha Deshmukh', roll: 104, semester: 5, division: 'A', status: 'Active', attendance: 95 },
  { id: 'STU-2405', name: 'Kabir Mehta', roll: 105, semester: 5, division: 'B', status: 'Inactive', attendance: 54 },
  { id: 'STU-2406', name: 'Sara Shaikh', roll: 106, semester: 5, division: 'A', status: 'Active', attendance: 88 },
  { id: 'STU-2407', name: 'Vihaan Joshi', roll: 107, semester: 3, division: 'A', status: 'Active', attendance: 79 },
  { id: 'STU-2408', name: 'Zoya Merchant', roll: 108, semester: 3, division: 'B', status: 'Active', attendance: 97 },
  { id: 'STU-2409', name: 'Arjun Kulkarni', roll: 109, semester: 3, division: 'A', status: 'Active', attendance: 73 },
  { id: 'STU-2410', name: 'Mira Fernandes', roll: 110, semester: 3, division: 'B', status: 'Active', attendance: 91 },
];

const attendanceData: DataRow[] = [
  { id: 'ATT-501', student_id: 'STU-2401', date: '2026-10-08', subject: 'Computer Networks', status: 'Present' },
  { id: 'ATT-502', student_id: 'STU-2402', date: '2026-10-08', subject: 'Network Security', status: 'Present' },
  { id: 'ATT-503', student_id: 'STU-2403', date: '2026-10-08', subject: 'Computer Networks', status: 'Absent' },
  { id: 'ATT-504', student_id: 'STU-2404', date: '2026-10-08', subject: 'Python Programming', status: 'Present' },
  { id: 'ATT-505', student_id: 'STU-2405', date: '2026-10-08', subject: 'Network Security', status: 'Late' },
  { id: 'ATT-506', student_id: 'STU-2406', date: '2026-10-08', subject: 'Python Programming', status: 'Present' },
  { id: 'ATT-507', student_id: 'STU-2407', date: '2026-10-07', subject: 'Computer Networks', status: 'Present' },
  { id: 'ATT-508', student_id: 'STU-2408', date: '2026-10-07', subject: 'Network Security', status: 'Present' },
];

const noticeData: DataRow[] = [
  { id: 'NOT-101', title: 'Unit Test 2 Schedule', audience: 'Semester 5', status: 'Published', priority: 'High' },
  { id: 'NOT-102', title: 'Practical Submission Reminder', audience: 'All Students', status: 'Published', priority: 'Normal' },
  { id: 'NOT-103', title: 'Updated Lecture Timetable', audience: 'Semester 3', status: 'Draft', priority: 'Normal' },
  { id: 'NOT-104', title: 'Department Meeting', audience: 'Teachers', status: 'Archived', priority: 'Low' },
];

const crData: DataRow[] = [
  { id: 'CR-001', student_id: 'STU-2401', division: 'A', semester: 5, permissions: 'Attendance, Notices', status: 'Active' },
  { id: 'CR-002', student_id: 'STU-2406', division: 'A', semester: 5, permissions: 'Notices, Notes', status: 'Active' },
  { id: 'CR-003', student_id: 'STU-2403', division: 'B', semester: 5, permissions: 'Attendance', status: 'Active' },
];

const tableList: TableInfo[] = [
  {
    id: 'students',
    name: 'students',
    description: 'Student profiles and academic details',
    rows: 1248,
    icon: Users,
    columns: ['id', 'name', 'roll', 'semester', 'division', 'status', 'attendance'],
    data: studentData,
  },
  {
    id: 'attendance',
    name: 'attendance',
    description: 'Attendance records and subject sessions',
    rows: 18642,
    icon: Activity,
    columns: ['id', 'student_id', 'date', 'subject', 'status'],
    data: attendanceData,
  },
  {
    id: 'notices',
    name: 'notices',
    description: 'Department announcements and circulars',
    rows: 86,
    icon: FileJson,
    columns: ['id', 'title', 'audience', 'status', 'priority'],
    data: noticeData,
  },
  {
    id: 'cr_assignments',
    name: 'cr_assignments',
    description: 'Class representative roles and permissions',
    rows: 42,
    icon: ShieldCheck,
    columns: ['id', 'student_id', 'division', 'semester', 'permissions', 'status'],
    data: crData,
  },
];

const formatNumber = (value: number) => value.toLocaleString('en-IN');

export function DataExplorerPage() {
  const [activeTable, setActiveTable] = useState('students');
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('All');
  const [semesterFilter, setSemesterFilter] = useState('All');
  const [sortColumn, setSortColumn] = useState('id');
  const [sortDirection, setSortDirection] = useState<'asc' | 'desc'>('asc');
  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] = useState('5');
  const [selectedRow, setSelectedRow] = useState<DataRow | null>(null);
  const [showSchema, setShowSchema] = useState(false);
  const [showQuery, setShowQuery] = useState(false);
  const [queryText, setQueryText] = useState('SELECT * FROM students LIMIT 10;');
  const [queryMessage, setQueryMessage] = useState('');
  const [refreshLabel, setRefreshLabel] = useState('Just now');

  const table = tableList.find((item) => item.id === activeTable) ?? tableList[0];
  const TableIcon = table.icon;

  const filteredData = useMemo(() => {
    let result = [...table.data];

    if (search.trim()) {
      const term = search.toLowerCase();
      result = result.filter((row) =>
        Object.values(row).some((value) => String(value).toLowerCase().includes(term))
      );
    }

    if (statusFilter !== 'All' && table.columns.includes('status')) {
      result = result.filter((row) => String(row.status) === statusFilter);
    }

    if (semesterFilter !== 'All' && table.columns.includes('semester')) {
      result = result.filter((row) => String(row.semester) === semesterFilter);
    }

    result.sort((a, b) => {
      const left = a[sortColumn];
      const right = b[sortColumn];

      if (left === undefined || right === undefined) return 0;

      const comparison =
        typeof left === 'number' && typeof right === 'number'
          ? left - right
          : String(left).localeCompare(String(right));

      return sortDirection === 'asc' ? comparison : -comparison;
    });

    return result;
  }, [table, search, statusFilter, semesterFilter, sortColumn, sortDirection]);

  const pageCount = Math.max(1, Math.ceil(filteredData.length / Number(pageSize)));
  const currentPage = Math.min(page, pageCount);
  const visibleRows = filteredData.slice(
    (currentPage - 1) * Number(pageSize),
    currentPage * Number(pageSize)
  );

  const changeTable = (id: string) => {
    const nextTable = tableList.find((item) => item.id === id);
    if (!nextTable) return;

    setActiveTable(id);
    setSearch('');
    setStatusFilter('All');
    setSemesterFilter('All');
    setSortColumn(nextTable.columns[0]);
    setSortDirection('asc');
    setPage(1);
    setSelectedRow(null);
    setShowSchema(false);
  };

  const exportCsv = () => {
    const escapeCsv = (value: unknown) => {
      const text = String(value ?? '');
      return `"${text.replace(/"/g, '""')}"`;
    };

    const lines = [
      table.columns.map(escapeCsv).join(','),
      ...filteredData.map((row) =>
        table.columns.map((column) => escapeCsv(row[column])).join(',')
      ),
    ];

    const blob = new Blob([lines.join('\r\n')], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const anchor = document.createElement('a');
    anchor.href = url;
    anchor.download = `${table.name}-demo-export.csv`;
    anchor.click();
    URL.revokeObjectURL(url);
  };

  const runDemoQuery = () => {
    const normalized = queryText.trim().toLowerCase();

    if (!normalized.startsWith('select ')) {
      setQueryMessage('Demo mode supports read-only SELECT queries only.');
      return;
    }

    if (/\b(insert|update|delete|drop|alter|truncate|create|grant|revoke)\b/i.test(normalized)) {
      setQueryMessage('Blocked: this explorer never runs database-changing SQL.');
      return;
    }

    const matchingTable = tableList.find((item) =>
      new RegExp(`\\bfrom\\s+${item.name}\\b`, 'i').test(queryText)
    );

    if (!matchingTable) {
      setQueryMessage('Choose a demo table name: students, attendance, notices, or cr_assignments.');
      return;
    }

    changeTable(matchingTable.id);
    setQueryMessage(`Demo preview loaded from ${matchingTable.name}. No database query was executed.`);
    setShowQuery(false);
  };

  const toggleSort = (column: string) => {
    if (sortColumn === column) {
      setSortDirection((current) => current === 'asc' ? 'desc' : 'asc');
    } else {
      setSortColumn(column);
      setSortDirection('asc');
    }
    setPage(1);
  };

  const resetFilters = () => {
    setSearch('');
    setStatusFilter('All');
    setSemesterFilter('All');
    setPage(1);
  };

  return (
    <div className="min-h-screen bg-[#f5f7fc] text-slate-800">
      <div className="mx-auto max-w-[1600px] space-y-6 p-5 sm:p-7 xl:p-9">

        {/* Header */}
        <section className="relative overflow-hidden rounded-[28px] bg-gradient-to-br from-[#111a35] via-[#18274a] to-[#273f78] p-7 text-white shadow-xl shadow-indigo-950/10 sm:p-9">
          <div className="pointer-events-none absolute -right-16 -top-28 h-80 w-80 rounded-full border border-white/10" />
          <div className="pointer-events-none absolute -right-4 -top-16 h-60 w-60 rounded-full border border-white/10" />
          <div className="pointer-events-none absolute bottom-[-100px] right-[22%] h-64 w-64 rounded-full bg-blue-400/10 blur-3xl" />

          <div className="relative z-10 flex flex-col justify-between gap-7 xl:flex-row xl:items-end">
            <div>
              <div className="mb-4 inline-flex items-center gap-2 rounded-full border border-white/15 bg-white/10 px-3 py-1.5 text-[11px] font-semibold text-blue-100">
                <Sparkles size={13} />
                MYGPM INTELLIGENCE
                <span className="h-1 w-1 rounded-full bg-emerald-300" />
                DEMO ENVIRONMENT
              </div>

              <h1 className="text-3xl font-black tracking-tight sm:text-4xl">
                Data Explorer<span className="text-blue-300">.</span>
              </h1>
              <p className="mt-3 max-w-xl text-sm leading-6 text-slate-300">
                Explore your data landscape, inspect table structures, filter records,
                and export a clean snapshot. One workspace. Total clarity.
              </p>

              <div className="mt-6 flex flex-wrap items-center gap-3 text-xs text-slate-300">
                <span className="inline-flex items-center gap-2 rounded-full bg-white/10 px-3 py-2">
                  <Database size={14} /> {tableList.length} demo tables
                </span>
                <span className="inline-flex items-center gap-2 rounded-full bg-white/10 px-3 py-2">
                  <LockKeyhole size={14} /> Read-only preview
                </span>
                <span className="inline-flex items-center gap-2 rounded-full bg-white/10 px-3 py-2">
                  <Clock3 size={14} /> Refreshed {refreshLabel}
                </span>
              </div>
            </div>

            <div className="flex flex-wrap gap-2">
              <button
                onClick={() => {
                  resetFilters();
                  setRefreshLabel('just now');
                }}
                className="inline-flex items-center gap-2 rounded-xl border border-white/15 bg-white/10 px-4 py-3 text-xs font-semibold text-white transition hover:bg-white/15"
              >
                <RefreshCw size={15} /> Refresh preview
              </button>
              <button
                onClick={() => setShowQuery(true)}
                className="inline-flex items-center gap-2 rounded-xl bg-white px-4 py-3 text-xs font-bold text-[#1d2c50] shadow-lg transition hover:bg-blue-50"
              >
                <Code2 size={15} /> Query workspace
              </button>
            </div>
          </div>
        </section>

        {/* Metrics */}
        <section className="grid grid-cols-1 gap-4 sm:grid-cols-2 2xl:grid-cols-4">
          {[
            {
              label: 'Total records',
              value: '19,018',
              note: 'Across demo tables',
              icon: Database,
              color: 'bg-blue-50 text-blue-600',
              trend: '4 collections',
            },
            {
              label: 'Student profiles',
              value: '1,248',
              note: 'Academic directory',
              icon: Users,
              color: 'bg-violet-50 text-violet-600',
              trend: 'Sample statistic',
            },
            {
              label: 'Attendance entries',
              value: '18,642',
              note: 'Attendance records',
              icon: Activity,
              color: 'bg-emerald-50 text-emerald-600',
              trend: 'Sample statistic',
            },
            {
              label: 'Data integrity',
              value: '99.2%',
              note: 'Illustrative indicator',
              icon: ShieldCheck,
              color: 'bg-amber-50 text-amber-600',
              trend: 'Not a live audit',
            },
          ].map((metric) => {
            const Icon = metric.icon;
            return (
              <div
                key={metric.label}
                className="group rounded-2xl border border-slate-200/80 bg-white p-5 shadow-sm transition duration-200 hover:-translate-y-1 hover:shadow-lg hover:shadow-slate-200/60"
              >
                <div className="flex items-start justify-between">
                  <div className={`flex h-11 w-11 items-center justify-center rounded-xl ${metric.color}`}>
                    <Icon size={21} />
                  </div>
                  <span className="rounded-full bg-slate-50 px-2.5 py-1 text-[10px] font-semibold text-slate-500">
                    {metric.trend}
                  </span>
                </div>
                <p className="mt-5 text-xs font-medium text-slate-500">{metric.label}</p>
                <div className="mt-1 flex items-end justify-between gap-2">
                  <p className="text-3xl font-black tracking-tight text-slate-800">{metric.value}</p>
                  <ArrowUpRight size={18} className="mb-1 text-emerald-500" />
                </div>
                <p className="mt-1 text-[11px] text-slate-400">{metric.note}</p>
              </div>
            );
          })}
        </section>

        {/* Workspace */}
        <section className="grid grid-cols-1 items-start gap-5 xl:grid-cols-[255px_minmax(0,1fr)]">

          {/* Table explorer */}
          <aside className="overflow-hidden rounded-2xl border border-slate-200/80 bg-white shadow-sm">
            <div className="border-b border-slate-100 p-5">
              <div className="flex items-center justify-between">
                <h2 className="text-sm font-extrabold text-slate-800">Data collections</h2>
                <span className="rounded-lg bg-slate-100 px-2 py-1 text-[10px] font-bold text-slate-500">
                  {tableList.length}
                </span>
              </div>
              <p className="mt-1 text-xs text-slate-400">Select a table to inspect</p>
            </div>

            <div className="space-y-1 p-3">
              {tableList.map((item) => {
                const Icon = item.icon;
                const active = activeTable === item.id;

                return (
                  <button
                    key={item.id}
                    onClick={() => changeTable(item.id)}
                    className={`w-full rounded-xl p-3 text-left transition ${
                      active
                        ? 'bg-[#edf2ff] ring-1 ring-[#dbe5ff]'
                        : 'hover:bg-slate-50'
                    }`}
                  >
                    <div className="flex items-center gap-3">
                      <div className={`flex h-9 w-9 shrink-0 items-center justify-center rounded-lg ${
                        active ? 'bg-[#355eea] text-white shadow-md shadow-blue-200' : 'bg-slate-100 text-slate-500'
                      }`}>
                        <Icon size={17} />
                      </div>
                      <div className="min-w-0 flex-1">
                        <p className={`truncate text-xs font-bold ${active ? 'text-[#3156d9]' : 'text-slate-700'}`}>
                          {item.name}
                        </p>
                        <p className="mt-1 text-[10px] text-slate-400">
                          {formatNumber(item.rows)} records
                        </p>
                      </div>
                      {active && <ChevronRight size={15} className="text-blue-600" />}
                    </div>
                  </button>
                );
              })}
            </div>

            <div className="m-3 rounded-xl border border-dashed border-slate-200 bg-slate-50 p-4">
              <div className="flex items-center gap-2 text-slate-600">
                <Layers3 size={16} />
                <span className="text-xs font-bold">Schema overview</span>
              </div>
              <p className="mt-2 text-[11px] leading-5 text-slate-500">
                Inspect the selected collection's fields and sample data types.
              </p>
              <button
                onClick={() => setShowSchema((current) => !current)}
                className="mt-3 inline-flex items-center gap-1.5 text-xs font-bold text-blue-600 hover:text-blue-800"
              >
                {showSchema ? 'Hide schema' : 'Explore schema'} <ArrowUpRight size={13} />
              </button>
            </div>
          </aside>

          {/* Table area */}
          <div className="min-w-0 space-y-5">
            <div className="rounded-2xl border border-slate-200/80 bg-white p-5 shadow-sm sm:p-6">
              <div className="flex flex-col justify-between gap-4 lg:flex-row lg:items-start">
                <div className="flex items-start gap-3">
                  <div className="flex h-12 w-12 shrink-0 items-center justify-center rounded-xl bg-gradient-to-br from-blue-500 to-indigo-600 text-white shadow-lg shadow-blue-200/70">
                    <TableIcon size={22} />
                  </div>
                  <div className="min-w-0">
                    <div className="flex flex-wrap items-center gap-2">
                      <h2 className="text-xl font-black tracking-tight text-slate-800">{table.name}</h2>
                      <span className="rounded-full bg-emerald-50 px-2.5 py-1 text-[10px] font-bold text-emerald-700">
                        <span className="mr-1 inline-block h-1.5 w-1.5 rounded-full bg-emerald-500" />
                        DEMO TABLE
                      </span>
                    </div>
                    <p className="mt-1 text-xs text-slate-500">{table.description}</p>
                  </div>
                </div>

                <div className="flex flex-wrap gap-2">
                  <button
                    onClick={() => setShowSchema((current) => !current)}
                    className="inline-flex items-center gap-2 rounded-lg border border-slate-200 px-3 py-2.5 text-xs font-semibold text-slate-600 transition hover:bg-slate-50"
                  >
                    <Eye size={14} /> Schema
                  </button>
                  <button
                    onClick={exportCsv}
                    className="inline-flex items-center gap-2 rounded-lg bg-[#315be8] px-3 py-2.5 text-xs font-bold text-white shadow-md shadow-blue-200 transition hover:bg-[#2549c8]"
                  >
                    <Download size={14} /> Export CSV
                  </button>
                </div>
              </div>

              {showSchema && (
                <div className="mt-5 rounded-xl border border-indigo-100 bg-gradient-to-br from-indigo-50/70 to-blue-50/40 p-4">
                  <div className="mb-3 flex items-center justify-between gap-2">
                    <div>
                      <p className="text-xs font-extrabold text-slate-800">Collection schema</p>
                      <p className="mt-1 text-[10px] text-slate-500">Inferred from sample rows, not live database metadata</p>
                    </div>
                    <Fingerprint size={18} className="text-indigo-500" />
                  </div>
                  <div className="grid grid-cols-1 gap-2 sm:grid-cols-2 xl:grid-cols-3">
                    {table.columns.map((column) => {
                      const sample = table.data[0]?.[column];
                      const type = typeof sample === 'number'
                        ? 'number'
                        : typeof sample === 'boolean'
                          ? 'boolean'
                          : 'string';

                      return (
                        <div key={column} className="flex items-center justify-between gap-3 rounded-lg border border-white bg-white/80 px-3 py-2.5">
                          <div className="flex min-w-0 items-center gap-2">
                            {column === 'id' ? <Fingerprint size={13} className="text-indigo-500" /> : <Database size={13} className="text-slate-400" />}
                            <span className="truncate text-xs font-semibold text-slate-700">{column}</span>
                          </div>
                          <span className="rounded-md bg-slate-100 px-2 py-1 font-mono text-[10px] text-slate-500">{type}</span>
                        </div>
                      );
                    })}
                  </div>
                </div>
              )}

              <div className="mt-6 grid grid-cols-1 gap-3 sm:grid-cols-3">
                <div className="rounded-xl bg-slate-50 p-3.5">
                  <p className="text-[10px] font-semibold uppercase tracking-wider text-slate-400">Estimated records</p>
                  <p className="mt-1.5 text-lg font-black text-slate-800">{formatNumber(table.rows)}</p>
                </div>
                <div className="rounded-xl bg-slate-50 p-3.5">
                  <p className="text-[10px] font-semibold uppercase tracking-wider text-slate-400">Fields</p>
                  <p className="mt-1.5 text-lg font-black text-slate-800">{table.columns.length}</p>
                </div>
                <div className="rounded-xl bg-slate-50 p-3.5">
                  <p className="text-[10px] font-semibold uppercase tracking-wider text-slate-400">Preview records</p>
                  <p className="mt-1.5 text-lg font-black text-slate-800">{filteredData.length}</p>
                </div>
              </div>
            </div>

            {/* Filters */}
            <div className="rounded-2xl border border-slate-200/80 bg-white p-4 shadow-sm sm:p-5">
              <div className="flex flex-col gap-3 lg:flex-row lg:items-center">
                <div className="relative min-w-0 flex-1">
                  <Search size={16} className="absolute left-3.5 top-1/2 -translate-y-1/2 text-slate-400" />
                  <input
                    value={search}
                    onChange={(event) => {
                      setSearch(event.target.value);
                      setPage(1);
                    }}
                    placeholder={`Search ${table.name} records...`}
                    className="h-11 w-full rounded-xl border border-slate-200 bg-slate-50 pl-10 pr-4 text-xs text-slate-700 outline-none transition placeholder:text-slate-400 focus:border-blue-400 focus:bg-white focus:ring-4 focus:ring-blue-50"
                  />
                </div>

                {table.columns.includes('status') && (
                  <div className="relative">
                    <Filter size={14} className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-slate-400" />
                    <select
                      value={statusFilter}
                      onChange={(event) => {
                        setStatusFilter(event.target.value);
                        setPage(1);
                      }}
                      className="h-11 w-full appearance-none rounded-xl border border-slate-200 bg-white pl-9 pr-9 text-xs font-semibold text-slate-600 outline-none focus:border-blue-400 sm:w-40"
                    >
                      <option value="All">All statuses</option>
                      {[...new Set(table.data.map((row) => String(row.status)))].map((status) => (
                        <option key={status} value={status}>{status}</option>
                      ))}
                    </select>
                    <ChevronDown size={14} className="pointer-events-none absolute right-3 top-1/2 -translate-y-1/2 text-slate-400" />
                  </div>
                )}

                {table.columns.includes('semester') && (
                  <div className="relative">
                    <select
                      value={semesterFilter}
                      onChange={(event) => {
                        setSemesterFilter(event.target.value);
                        setPage(1);
                      }}
                      className="h-11 w-full appearance-none rounded-xl border border-slate-200 bg-white px-3 pr-8 text-xs font-semibold text-slate-600 outline-none focus:border-blue-400 sm:w-36"
                    >
                      <option value="All">All semesters</option>
                      <option value="3">Semester 3</option>
                      <option value="5">Semester 5</option>
                    </select>
                    <ChevronDown size={14} className="pointer-events-none absolute right-3 top-1/2 -translate-y-1/2 text-slate-400" />
                  </div>
                )}

                <button
                  onClick={resetFilters}
                  className="inline-flex h-11 shrink-0 items-center justify-center gap-2 rounded-xl border border-slate-200 px-4 text-xs font-bold text-slate-500 transition hover:bg-slate-50"
                >
                  <RefreshCw size={13} /> Reset
                </button>
              </div>

              <div className="mt-4 flex flex-wrap items-center justify-between gap-2">
                <p className="text-[11px] text-slate-400">
                  Showing <span className="font-bold text-slate-600">{filteredData.length}</span> matching preview records
                </p>
                <span className="inline-flex items-center gap-1.5 text-[10px] font-semibold text-amber-600">
                  <LockKeyhole size={12} /> Read-only mode
                </span>
              </div>
            </div>

            {/* Data grid */}
            <div className="overflow-hidden rounded-2xl border border-slate-200/80 bg-white shadow-sm">
              <div className="flex flex-col justify-between gap-3 border-b border-slate-100 px-5 py-4 sm:flex-row sm:items-center">
                <div>
                  <h3 className="text-sm font-extrabold text-slate-800">Record browser</h3>
                  <p className="mt-1 text-[11px] text-slate-400">Select any row to inspect its fields</p>
                </div>
                <div className="inline-flex items-center gap-2 self-start rounded-lg bg-blue-50 px-3 py-2 text-[10px] font-bold text-blue-700">
                  <Check size={13} /> Preview ready
                </div>
              </div>

              <div className="overflow-x-auto">
                <table className="w-full min-w-[680px] border-collapse text-left">
                  <thead>
                    <tr className="bg-[#f8faff]">
                      {table.columns.map((column) => (
                        <th key={column} className="whitespace-nowrap border-b border-slate-100 px-4 py-3.5">
                          <button
                            onClick={() => toggleSort(column)}
                            className="inline-flex items-center gap-1.5 text-[10px] font-extrabold uppercase tracking-wider text-slate-500 transition hover:text-blue-600"
                          >
                            {column}
                            <ArrowDownUp size={11} className={sortColumn === column ? 'text-blue-600' : 'text-slate-300'} />
                            {sortColumn === column && (
                              <span className="text-[9px] text-blue-600">{sortDirection === 'asc' ? '↑' : '↓'}</span>
                            )}
                          </button>
                        </th>
                      ))}
                      <th className="whitespace-nowrap border-b border-slate-100 px-4 py-3.5 text-[10px] font-extrabold uppercase tracking-wider text-slate-400">
                        Inspect
                      </th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {visibleRows.map((row, index) => (
                      <tr
                        key={String(row.id ?? index)}
                        onClick={() => setSelectedRow(row)}
                        className="cursor-pointer transition hover:bg-blue-50/50"
                      >
                        {table.columns.map((column) => {
                          const value = row[column];
                          const isStatus = column === 'status';
                          const statusText = String(value);

                          return (
                            <td key={column} className="whitespace-nowrap px-4 py-4 text-xs text-slate-600">
                              {isStatus ? (
                                <span className={`inline-flex items-center gap-1.5 rounded-full px-2.5 py-1 text-[10px] font-bold ${
                                  ['Active', 'Present', 'Published'].includes(statusText)
                                    ? 'bg-emerald-50 text-emerald-700'
                                    : ['Absent', 'Inactive'].includes(statusText)
                                      ? 'bg-rose-50 text-rose-700'
                                      : statusText === 'Draft' || statusText === 'Late'
                                        ? 'bg-amber-50 text-amber-700'
                                        : 'bg-slate-100 text-slate-600'
                                }`}>
                                  <span className="h-1.5 w-1.5 rounded-full bg-current" />
                                  {statusText}
                                </span>
                              ) : column === 'attendance' ? (
                                <span className={`font-bold ${Number(value) < 75 ? 'text-rose-600' : 'text-emerald-600'}`}>
                                  {value}%
                                </span>
                              ) : column === 'name' || column === 'title' ? (
                                <span className="font-semibold text-slate-800">{String(value)}</span>
                              ) : (
                                <span className={column === 'id' ? 'font-mono text-[11px] text-blue-700' : ''}>
                                  {String(value)}
                                </span>
                              )}
                            </td>
                          );
                        })}
                        <td className="px-4 py-4">
                          <button
                            onClick={(event) => {
                              event.stopPropagation();
                              setSelectedRow(row);
                            }}
                            aria-label={`Inspect record ${String(row.id ?? '')}`}
                            className="flex h-8 w-8 items-center justify-center rounded-lg border border-slate-200 text-slate-400 transition hover:border-blue-200 hover:bg-blue-50 hover:text-blue-600"
                          >
                            <Eye size={14} />
                          </button>
                        </td>
                      </tr>
                    ))}

                    {visibleRows.length === 0 && (
                      <tr>
                        <td colSpan={table.columns.length + 1} className="px-6 py-16 text-center">
                          <div className="mx-auto flex h-12 w-12 items-center justify-center rounded-2xl bg-slate-100 text-slate-400">
                            <Search size={21} />
                          </div>
                          <p className="mt-3 text-sm font-bold text-slate-700">No matching records</p>
                          <p className="mt-1 text-xs text-slate-400">Try a different search or reset your filters.</p>
                          <button onClick={resetFilters} className="mt-3 text-xs font-bold text-blue-600 hover:underline">
                            Clear all filters
                          </button>
                        </td>
                      </tr>
                    )}
                  </tbody>
                </table>
              </div>

              <div className="flex flex-col justify-between gap-3 border-t border-slate-100 bg-white px-5 py-4 sm:flex-row sm:items-center">
                <div className="flex items-center gap-2 text-[11px] text-slate-500">
                  Rows per page
                  <select
                    value={pageSize}
                    onChange={(event) => {
                      setPageSize(event.target.value);
                      setPage(1);
                    }}
                    className="rounded-lg border border-slate-200 bg-white px-2 py-1.5 text-xs font-semibold outline-none focus:border-blue-400"
                  >
                    <option value="5">5</option>
                    <option value="8">8</option>
                    <option value="10">10</option>
                  </select>
                  <span className="ml-2 text-slate-400">
                    Page {currentPage} of {pageCount}
                  </span>
                </div>

                <div className="flex items-center gap-2">
                  <button
                    disabled={currentPage <= 1}
                    onClick={() => setPage((value) => Math.max(1, value - 1))}
                    className="flex h-9 w-9 items-center justify-center rounded-lg border border-slate-200 text-slate-600 transition hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-30"
                    aria-label="Previous page"
                  >
                    <ArrowLeft size={15} />
                  </button>
                  <button
                    disabled={currentPage >= pageCount}
                    onClick={() => setPage((value) => Math.min(pageCount, value + 1))}
                    className="flex h-9 w-9 items-center justify-center rounded-lg border border-slate-200 text-slate-600 transition hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-30"
                    aria-label="Next page"
                  >
                    <ArrowRight size={15} />
                  </button>
                </div>
              </div>
            </div>

            {/* Bottom info */}
            <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
              <div className="flex gap-3 rounded-2xl border border-blue-100 bg-gradient-to-br from-blue-50 to-indigo-50 p-5">
                <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-white text-blue-600 shadow-sm">
                  <BarChart3 size={19} />
                </div>
                <div>
                  <h3 className="text-xs font-extrabold text-slate-800">Built for clarity</h3>
                  <p className="mt-1.5 text-[11px] leading-5 text-slate-500">
                    Search, sort, filter and export the visible demo records without changing source data.
                  </p>
                </div>
              </div>
              <div className="flex gap-3 rounded-2xl border border-emerald-100 bg-gradient-to-br from-emerald-50 to-teal-50 p-5">
                <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-white text-emerald-600 shadow-sm">
                  <LockKeyhole size={19} />
                </div>
                <div>
                  <h3 className="text-xs font-extrabold text-slate-800">Privacy by design</h3>
                  <p className="mt-1.5 text-[11px] leading-5 text-slate-500">
                    This screen uses local sample records. Connect a verified, permission-controlled backend before exposing real student data.
                  </p>
                </div>
              </div>
            </div>

            {queryMessage && (
              <div className="flex items-start gap-2 rounded-xl border border-blue-100 bg-blue-50 px-4 py-3 text-xs leading-5 text-blue-800">
                <CircleHelp size={15} className="mt-0.5 shrink-0" />
                <span className="flex-1">{queryMessage}</span>
                <button onClick={() => setQueryMessage('')} aria-label="Dismiss message">
                  <X size={14} />
                </button>
              </div>
            )}
          </div>
        </section>

        <footer className="flex flex-col justify-between gap-2 border-t border-slate-200 pt-5 text-[10px] text-slate-400 sm:flex-row sm:items-center">
          <p>MyGPM · Data Explorer · Interface preview</p>
          <p className="inline-flex items-center gap-1.5">
            <span className="h-1.5 w-1.5 rounded-full bg-emerald-500" />
            Local demo mode · No live database writes
          </p>
        </footer>
      </div>

      {/* Record details drawer */}
      {selectedRow && (
        <div className="fixed inset-0 z-[100] flex justify-end bg-slate-950/35 backdrop-blur-[2px]" onClick={() => setSelectedRow(null)}>
          <aside
            onClick={(event) => event.stopPropagation()}
            className="flex h-full w-full max-w-lg flex-col overflow-y-auto bg-white shadow-2xl"
          >
            <div className="relative overflow-hidden bg-gradient-to-br from-[#152344] to-[#3154a0] p-6 text-white">
              <div className="absolute -right-8 -top-10 h-40 w-40 rounded-full border border-white/10" />
              <div className="relative flex items-start justify-between gap-3">
                <div>
                  <div className="inline-flex items-center gap-2 rounded-full bg-white/10 px-2.5 py-1 text-[10px] font-semibold text-blue-100">
                    <Eye size={12} /> RECORD INSPECTOR
                  </div>
                  <h2 className="mt-4 text-xl font-black">Record details</h2>
                  <p className="mt-1 text-xs text-blue-100/80">{table.name}</p>
                </div>
                <button
                  onClick={() => setSelectedRow(null)}
                  className="flex h-9 w-9 items-center justify-center rounded-xl bg-white/10 transition hover:bg-white/20"
                  aria-label="Close record details"
                >
                  <X size={17} />
                </button>
              </div>
            </div>

            <div className="flex-1 space-y-3 p-6">
              <div className="mb-5 rounded-xl border border-amber-100 bg-amber-50 p-3 text-[11px] leading-5 text-amber-800">
                This is a sample record for interface preview. It is not fetched from Supabase.
              </div>

              {table.columns.map((column) => {
                const value = selectedRow[column];
                return (
                  <div key={column} className="rounded-xl border border-slate-100 bg-slate-50/70 p-4">
                    <p className="text-[10px] font-bold uppercase tracking-wider text-slate-400">{column}</p>
                    <p className="mt-2 break-words text-sm font-semibold text-slate-800">
                      {column === 'attendance' ? `${value}%` : String(value ?? '—')}
                    </p>
                  </div>
                );
              })}

              <div className="rounded-xl border border-slate-200 p-4">
                <div className="flex items-center gap-2 text-slate-600">
                  <ShieldCheck size={16} />
                  <span className="text-xs font-bold">Access status</span>
                </div>
                <p className="mt-2 text-[11px] leading-5 text-slate-500">
                  Inspection only. Editing and deletion are intentionally disabled in this demo.
                </p>
              </div>
            </div>

            <div className="border-t border-slate-100 p-5">
              <button
                onClick={() => setSelectedRow(null)}
                className="w-full rounded-xl bg-[#315be8] px-4 py-3 text-xs font-bold text-white transition hover:bg-[#2549c8]"
              >
                Done inspecting
              </button>
            </div>
          </aside>
        </div>
      )}

      {/* Query workspace modal */}
      {showQuery && (
        <div className="fixed inset-0 z-[110] flex items-center justify-center overflow-y-auto bg-slate-950/50 p-4 backdrop-blur-sm">
          <div className="my-auto w-full max-w-2xl overflow-hidden rounded-2xl bg-white shadow-2xl">
            <div className="flex items-start justify-between gap-3 border-b border-slate-100 bg-slate-50 p-5 sm:p-6">
              <div className="flex items-start gap-3">
                <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-[#172746] text-white">
                  <Code2 size={20} />
                </div>
                <div>
                  <h2 className="text-base font-black text-slate-800">Query workspace</h2>
                  <p className="mt-1 text-xs text-slate-500">Preview supported table names using local sample data.</p>
                </div>
              </div>
              <button
                onClick={() => setShowQuery(false)}
                className="flex h-8 w-8 items-center justify-center rounded-lg text-slate-400 transition hover:bg-slate-200 hover:text-slate-700"
                aria-label="Close query workspace"
              >
                <X size={17} />
              </button>
            </div>

            <div className="p-5 sm:p-6">
              <div className="mb-3 flex items-center justify-between">
                <label htmlFor="demo-query" className="text-xs font-bold text-slate-700">SQL preview</label>
                <span className="rounded-md bg-amber-50 px-2 py-1 text-[10px] font-bold text-amber-700">
                  SIMULATED · READ ONLY
                </span>
              </div>

              <textarea
                id="demo-query"
                value={queryText}
                onChange={(event) => setQueryText(event.target.value)}
                rows={5}
                spellCheck={false}
                className="w-full resize-y rounded-xl border border-slate-700 bg-[#111b2e] p-4 font-mono text-xs leading-6 text-emerald-300 outline-none focus:ring-4 focus:ring-blue-100"
              />

              <div className="mt-3 flex flex-wrap gap-2">
                {tableList.map((item) => (
                  <button
                    key={item.id}
                    onClick={() => setQueryText(`SELECT * FROM ${item.name} LIMIT 10;`)}
                    className="rounded-lg border border-slate-200 px-2.5 py-1.5 font-mono text-[10px] text-slate-600 transition hover:border-blue-200 hover:bg-blue-50 hover:text-blue-700"
                  >
                    {item.name}
                  </button>
                ))}
              </div>

              <div className="mt-4 rounded-xl border border-amber-100 bg-amber-50 p-3.5">
                <p className="text-[11px] leading-5 text-amber-800">
                  For safety, this is not a real SQL editor. It only recognises supported demo table names and switches the local preview. No SQL is sent to Supabase.
                </p>
              </div>

              {queryMessage && (
                <p className="mt-3 text-xs leading-5 text-blue-700">{queryMessage}</p>
              )}

              <div className="mt-5 flex flex-col-reverse gap-2 sm:flex-row sm:justify-end">
                <button
                  onClick={() => setShowQuery(false)}
                  className="rounded-xl border border-slate-200 px-4 py-3 text-xs font-bold text-slate-600 transition hover:bg-slate-50"
                >
                  Cancel
                </button>
                <button
                  onClick={runDemoQuery}
                  className="inline-flex items-center justify-center gap-2 rounded-xl bg-[#315be8] px-5 py-3 text-xs font-bold text-white shadow-md shadow-blue-200 transition hover:bg-[#2549c8]"
                >
                  <Code2 size={14} /> Preview selected table
                </button>
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}