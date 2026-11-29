
import { useMemo, useState, type FormEvent } from 'react';
import {
  CalendarRange,
  GraduationCap,
  CalendarDays,
  CheckCircle2,
  Clock3,
  Archive,
  Search,
  Plus,
  X,
  ArrowRight,
  ArrowLeftRight,
  BookOpen,
  Users,
  ChevronRight,
  Sparkles,
  AlertCircle,
  Eye,
  Pencil,
  Trash2,
  RotateCcw,
  Download,
  Filter,
  Check,
} from 'lucide-react';

type TermStatus = 'Active' | 'Upcoming' | 'Completed';

type AcademicTerm = {
  id: string;
  name: string;
  academicYear: string;
  startDate: string;
  endDate: string;
  semester: string;
  status: TermStatus;
  description: string;
  studentCount: number;
};

const initialTerms: AcademicTerm[] = [
  {
    id: 'TERM-001',
    name: 'Odd Term',
    academicYear: '2026–27',
    startDate: '2026-06-15',
    endDate: '2026-11-15',
    semester: 'Semester 5',
    status: 'Active',
    description: 'Odd semester academic session',
    studentCount: 84,
  },
  {
    id: 'TERM-002',
    name: 'Even Term',
    academicYear: '2026–27',
    startDate: '2026-12-01',
    endDate: '2027-04-30',
    semester: 'Semester 6',
    status: 'Upcoming',
    description: 'Even semester academic session',
    studentCount: 0,
  },
  {
    id: 'TERM-003',
    name: 'Even Term',
    academicYear: '2025–26',
    startDate: '2025-12-01',
    endDate: '2026-04-30',
    semester: 'Semester 4',
    status: 'Completed',
    description: 'Previous academic session',
    studentCount: 82,
  },
  {
    id: 'TERM-004',
    name: 'Odd Term',
    academicYear: '2025–26',
    startDate: '2025-06-16',
    endDate: '2025-11-15',
    semester: 'Semester 3',
    status: 'Completed',
    description: 'Previous odd semester session',
    studentCount: 80,
  },
];

const statusStyles: Record<TermStatus, string> = {
  Active: 'bg-emerald-50 text-emerald-700 ring-emerald-200',
  Upcoming: 'bg-blue-50 text-blue-700 ring-blue-200',
  Completed: 'bg-slate-100 text-slate-600 ring-slate-200',
};

const semesterOptions = [
  'Semester 1',
  'Semester 2',
  'Semester 3',
  'Semester 4',
  'Semester 5',
  'Semester 6',
];

function formatDate(date: string) {
  if (!date) return 'Not set';

  return new Date(`${date}T00:00:00`).toLocaleDateString('en-IN', {
    day: 'numeric',
    month: 'short',
    year: 'numeric',
  });
}

function exportTerms(terms: AcademicTerm[]) {
  const headers = [
    'ID',
    'Term',
    'Academic Year',
    'Semester',
    'Start Date',
    'End Date',
    'Status',
    'Student Count',
  ];

  const rows = terms.map((term) => [
    term.id,
    term.name,
    term.academicYear,
    term.semester,
    term.startDate,
    term.endDate,
    term.status,
    String(term.studentCount),
  ]);

  const csv = [headers, ...rows]
    .map((row) =>
      row.map((value) => `"${value.replace(/"/g, '""')}"`).join(',')
    )
    .join('\n');

  const url = URL.createObjectURL(
    new Blob([csv], { type: 'text/csv;charset=utf-8;' })
  );

  const link = document.createElement('a');
  link.href = url;
  link.download = 'mygpm-academic-terms-preview.csv';
  link.click();
  URL.revokeObjectURL(url);
}

export function AcademicTermsPage() {
  const [terms, setTerms] = useState<AcademicTerm[]>(initialTerms);
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('All Statuses');
  const [semesterFilter, setSemesterFilter] = useState('All Semesters');
  const [modal, setModal] = useState<'add' | 'edit' | 'rollover' | 'view' | null>(null);
  const [selectedTerm, setSelectedTerm] = useState<AcademicTerm | null>(null);
  const [message, setMessage] = useState('');
  const [messageType, setMessageType] = useState<'success' | 'error' | 'info'>('info');
  const [showFilters, setShowFilters] = useState(false);
  const [form, setForm] = useState({
    name: 'Odd Term',
    academicYear: '2027–28',
    semester: 'Semester 1',
    startDate: '',
    endDate: '',
    description: '',
  });
  const [rolloverTarget, setRolloverTarget] = useState('2027–28');

  const activeCount = terms.filter((term) => term.status === 'Active').length;
  const upcomingCount = terms.filter((term) => term.status === 'Upcoming').length;
  const completedCount = terms.filter((term) => term.status === 'Completed').length;
  const studentCount = terms
    .filter((term) => term.status !== 'Completed')
    .reduce((sum, term) => sum + term.studentCount, 0);

  const filteredTerms = useMemo(() => {
    const query = search.trim().toLowerCase();

    return terms.filter((term) => {
      const matchesSearch = [
        term.id,
        term.name,
        term.academicYear,
        term.semester,
        term.description,
      ].some((value) => value.toLowerCase().includes(query));

      const matchesStatus =
        statusFilter === 'All Statuses' || term.status === statusFilter;

      const matchesSemester =
        semesterFilter === 'All Semesters' || term.semester === semesterFilter;

      return matchesSearch && matchesStatus && matchesSemester;
    });
  }, [terms, search, statusFilter, semesterFilter]);

  function notify(text: string, type: 'success' | 'error' | 'info' = 'info') {
    setMessage(text);
    setMessageType(type);
  }

  function openAdd() {
    setSelectedTerm(null);
    setForm({
      name: 'Odd Term',
      academicYear: '2027–28',
      semester: 'Semester 1',
      startDate: '',
      endDate: '',
      description: '',
    });
    setModal('add');
  }

  function openEdit(term: AcademicTerm) {
    setSelectedTerm(term);
    setForm({
      name: term.name,
      academicYear: term.academicYear,
      semester: term.semester,
      startDate: term.startDate,
      endDate: term.endDate,
      description: term.description,
    });
    setModal('edit');
  }

  function handleSave(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();

    if (form.endDate < form.startDate) {
      notify('End date must be after the start date.', 'error');
      return;
    }

    if (
      terms.some(
        (term) =>
          term.id !== selectedTerm?.id &&
          term.academicYear === form.academicYear &&
          term.semester === form.semester
      )
    ) {
      notify('A term already exists for this academic year and semester.', 'error');
      return;
    }

    if (modal === 'edit' && selectedTerm) {
      setTerms((current) =>
        current.map((term) =>
          term.id === selectedTerm.id
            ? {
                ...term,
                ...form,
                status: term.status,
              }
            : term
        )
      );
      notify('Term updated in the local preview.', 'success');
    } else {
      const newTerm: AcademicTerm = {
        id: `TERM-${Date.now().toString().slice(-6)}`,
        ...form,
        status: 'Upcoming',
        description: form.description || 'New academic session',
        studentCount: 0,
      };

      setTerms((current) => [newTerm, ...current]);
      notify('Academic term added to the local preview.', 'success');
    }

    setModal(null);
  }

  function openRollover(term: AcademicTerm) {
    setSelectedTerm(term);
    setRolloverTarget(term.academicYear);
    setModal('rollover');
  }

  function handleRollover() {
    if (!selectedTerm) return;

    const exists = terms.some(
      (term) =>
        term.academicYear === rolloverTarget &&
        term.semester === selectedTerm.semester
    );

    if (exists) {
      notify('A term for that semester and academic year already exists.', 'error');
      return;
    }

    const rolloverTerm: AcademicTerm = {
      ...selectedTerm,
      id: `TERM-${Date.now().toString().slice(-6)}`,
      academicYear: rolloverTarget,
      status: 'Upcoming',
      description: `Preview rollover from ${selectedTerm.academicYear}`,
      studentCount: 0,
    };

    setTerms((current) => [rolloverTerm, ...current]);
    setModal(null);
    notify(
      'A rollover preview term was created with zero student records. No students were moved.',
      'success'
    );
  }

  function deleteTerm(term: AcademicTerm) {
    if (!window.confirm(`Remove "${term.name} ${term.academicYear}" from this local preview?`)) {
      return;
    }

    setTerms((current) => current.filter((item) => item.id !== term.id));
    notify('Term removed from the local preview.', 'success');
  }

  function clearFilters() {
    setSearch('');
    setStatusFilter('All Statuses');
    setSemesterFilter('All Semesters');
  }

  const stats = [
    {
      title: 'Total Terms',
      value: terms.length,
      subtitle: 'Across all sample years',
      icon: CalendarRange,
      iconBg: 'bg-blue-100 text-blue-700',
      cardBg: 'from-blue-50 to-white',
      border: 'border-blue-100',
      progress: 100,
      bar: 'bg-blue-500',
    },
    {
      title: 'Active Terms',
      value: activeCount,
      subtitle: 'Currently marked active',
      icon: CheckCircle2,
      iconBg: 'bg-emerald-100 text-emerald-700',
      cardBg: 'from-emerald-50 to-white',
      border: 'border-emerald-100',
      progress: terms.length ? (activeCount / terms.length) * 100 : 0,
      bar: 'bg-emerald-500',
    },
    {
      title: 'Upcoming Terms',
      value: upcomingCount,
      subtitle: 'Scheduled in the preview',
      icon: Clock3,
      iconBg: 'bg-violet-100 text-violet-700',
      cardBg: 'from-violet-50 to-white',
      border: 'border-violet-100',
      progress: terms.length ? (upcomingCount / terms.length) * 100 : 0,
      bar: 'bg-violet-500',
    },
    {
      title: 'Completed Terms',
      value: completedCount,
      subtitle: 'Historical sample sessions',
      icon: Archive,
      iconBg: 'bg-amber-100 text-amber-700',
      cardBg: 'from-amber-50 to-white',
      border: 'border-amber-100',
      progress: terms.length ? (completedCount / terms.length) * 100 : 0,
      bar: 'bg-amber-500',
    },
  ];

  return (
    <div className="min-h-screen bg-[#f5f7fc] px-4 py-6 sm:px-6 lg:px-8">
      <div className="mx-auto max-w-[1500px] space-y-6">

        {/* Header */}
        <header className="flex flex-col justify-between gap-4 lg:flex-row lg:items-end">
          <div>
            <p className="text-sm font-semibold text-violet-700">
              Academic Administration
            </p>
            <h1 className="mt-1 text-3xl font-bold tracking-tight text-slate-900">
              Academic Terms & Rollover
            </h1>
            <p className="mt-2 max-w-2xl text-sm leading-6 text-slate-500">
              Organise academic sessions, review semester timelines and prepare
              the next term.
            </p>
          </div>

          <div className="flex flex-wrap gap-2">
            <button
              type="button"
              onClick={() => exportTerms(filteredTerms)}
              className="inline-flex items-center gap-2 rounded-lg border border-slate-200 bg-white px-4 py-2.5 text-sm font-semibold text-slate-700 hover:bg-slate-50"
            >
              <Download className="h-4 w-4" />
              Export CSV
            </button>
            <button
              type="button"
              onClick={openAdd}
              className="inline-flex items-center gap-2 rounded-lg bg-violet-700 px-4 py-2.5 text-sm font-semibold text-white shadow-sm hover:bg-violet-800"
            >
              <Plus className="h-4 w-4" />
              Add Academic Term
            </button>
          </div>
        </header>

        <div className="flex items-start gap-3 rounded-xl border border-violet-200 bg-violet-50 px-4 py-3.5 text-sm text-violet-900">
          <Sparkles className="mt-0.5 h-5 w-5 shrink-0" />
          <div>
            <p className="font-semibold">Interactive preview mode</p>
            <p className="mt-0.5 leading-5 text-violet-800">
              Add, edit, filter and preview rollover terms here. Changes remain
              local to this page and are not saved to Supabase.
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

        {/* Summary cards */}
        <section className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
          {stats.map((stat) => {
            const Icon = stat.icon;

            return (
              <article
                key={stat.title}
                className={`rounded-2xl border bg-gradient-to-br ${stat.cardBg} ${stat.border} p-5 shadow-sm transition hover:-translate-y-0.5 hover:shadow-md`}
              >
                <div className="flex items-start justify-between gap-3">
                  <div className={`flex h-11 w-11 items-center justify-center rounded-xl ${stat.iconBg}`}>
                    <Icon className="h-5 w-5" />
                  </div>
                  <span className="rounded-full bg-white/80 px-2.5 py-1 text-xs font-semibold text-slate-500">
                    Preview
                  </span>
                </div>
                <p className="mt-4 text-sm font-medium text-slate-500">{stat.title}</p>
                <p className="mt-1 text-3xl font-bold text-slate-900">{stat.value}</p>
                <p className="mt-1 text-xs text-slate-500">{stat.subtitle}</p>
                <div className="mt-4 h-1.5 overflow-hidden rounded-full bg-slate-200/70">
                  <div
                    className={`h-full rounded-full ${stat.bar}`}
                    style={{ width: `${stat.progress}%` }}
                  />
                </div>
              </article>
            );
          })}
        </section>

        {/* Timeline and rollover panel */}
        <section className="grid gap-5 xl:grid-cols-5">
          <article className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6 xl:col-span-3">
            <div className="flex items-center gap-3">
              <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-blue-100 text-blue-700">
                <CalendarDays className="h-5 w-5" />
              </div>
              <div>
                <h2 className="font-bold text-slate-900">Academic timeline</h2>
                <p className="mt-1 text-xs text-slate-500">
                  Explore your sample academic sessions
                </p>
              </div>
            </div>

            <div className="mt-6 space-y-4">
              {terms
                .slice()
                .sort((a, b) => b.startDate.localeCompare(a.startDate))
                .slice(0, 4)
                .map((term, index) => (
                  <div key={term.id} className="flex gap-3">
                    <div className="flex flex-col items-center">
                      <div className={`flex h-9 w-9 shrink-0 items-center justify-center rounded-full ${
                        term.status === 'Active'
                          ? 'bg-emerald-100 text-emerald-700'
                          : term.status === 'Upcoming'
                            ? 'bg-blue-100 text-blue-700'
                            : 'bg-slate-100 text-slate-500'
                      }`}>
                        {term.status === 'Active' ? (
                          <CheckCircle2 className="h-4 w-4" />
                        ) : term.status === 'Upcoming' ? (
                          <Clock3 className="h-4 w-4" />
                        ) : (
                          <Archive className="h-4 w-4" />
                        )}
                      </div>
                      {index < Math.min(terms.length, 4) - 1 && (
                        <div className="my-1 min-h-6 w-px flex-1 bg-slate-200" />
                      )}
                    </div>

                    <button
                      type="button"
                      onClick={() => {
                        setSelectedTerm(term);
                        setModal('view');
                      }}
                      className="mb-2 min-w-0 flex-1 rounded-xl border border-slate-100 p-3 text-left transition hover:border-blue-200 hover:bg-blue-50/40"
                    >
                      <div className="flex flex-wrap items-center justify-between gap-2">
                        <p className="text-sm font-semibold text-slate-800">
                          {term.name} · {term.academicYear}
                        </p>
                        <span className={`rounded-full px-2.5 py-1 text-xs font-semibold ring-1 ring-inset ${statusStyles[term.status]}`}>
                          {term.status}
                        </span>
                      </div>
                      <p className="mt-1 text-xs text-slate-500">
                        {term.semester} · {formatDate(term.startDate)} – {formatDate(term.endDate)}
                      </p>
                    </button>
                  </div>
                ))}
            </div>
          </article>

          <article className="relative overflow-hidden rounded-2xl bg-gradient-to-br from-violet-700 via-indigo-700 to-blue-700 p-6 text-white shadow-lg shadow-violet-200/50 xl:col-span-2">
            <div className="pointer-events-none absolute -right-12 -top-12 h-44 w-44 rounded-full border border-white/15" />
            <div className="pointer-events-none absolute -right-3 -top-3 h-28 w-28 rounded-full border border-white/10" />

            <div className="relative">
              <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-white/15">
                <ArrowLeftRight className="h-5 w-5" />
              </div>
              <h2 className="mt-5 text-xl font-bold">Academic rollover</h2>
              <p className="mt-2 text-sm leading-6 text-indigo-100">
                Prepare a preview of the next academic session without moving
                real student records.
              </p>

              <div className="mt-6 rounded-xl border border-white/15 bg-white/10 p-4">
                <p className="text-xs font-medium text-indigo-100">Available sample records</p>
                <p className="mt-1 text-3xl font-bold">{studentCount}</p>
                <p className="mt-1 text-xs text-indigo-100">
                  Students across active and upcoming terms
                </p>
              </div>

              <label className="mt-5 block text-xs font-semibold text-indigo-100">
                Target academic year
                <select
                  value={rolloverTarget}
                  onChange={(event) => setRolloverTarget(event.target.value)}
                  className="mt-2 h-11 w-full rounded-lg border border-white/20 bg-white px-3 text-sm font-medium text-slate-800 outline-none focus:ring-2 focus:ring-white/50"
                >
                  <option>2026–27</option>
                  <option>2027–28</option>
                  <option>2028–29</option>
                  <option>2029–30</option>
                </select>
              </label>

              <button
                type="button"
                onClick={() => {
                  const source = terms.find((term) => term.status === 'Active');
                  if (!source) {
                    notify('Add or select an active term before preparing a rollover.', 'error');
                    return;
                  }
                  openRollover(source);
                }}
                className="mt-4 inline-flex w-full items-center justify-center gap-2 rounded-lg bg-white px-4 py-3 text-sm font-bold text-indigo-800 transition hover:bg-indigo-50"
              >
                Prepare Rollover Preview
                <ChevronRight className="h-4 w-4" />
              </button>
              <p className="mt-3 text-xs leading-5 text-indigo-100">
                Preview only. No students will be promoted or transferred.
              </p>
            </div>
          </article>
        </section>

        {/* Term records */}
        <section className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm">
          <div className="border-b border-slate-100 p-5 sm:p-6">
            <div className="flex flex-col justify-between gap-4 lg:flex-row lg:items-center">
              <div>
                <h2 className="text-lg font-bold text-slate-900">Academic term records</h2>
                <p className="mt-1 text-sm text-slate-500">
                  Search, inspect, edit and manage local preview terms.
                </p>
              </div>
              <button
                type="button"
                onClick={openAdd}
                className="inline-flex items-center justify-center gap-2 rounded-lg bg-violet-700 px-4 py-2.5 text-sm font-semibold text-white hover:bg-violet-800"
              >
                <Plus className="h-4 w-4" />
                Add Term
              </button>
            </div>

            <div className="mt-5 flex flex-col gap-3 lg:flex-row">
              <div className="relative min-w-0 flex-1">
                <Search className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
                <input
                  value={search}
                  onChange={(event) => setSearch(event.target.value)}
                  placeholder="Search term, year or semester..."
                  className="h-11 w-full rounded-lg border border-slate-200 pl-10 pr-3 text-sm outline-none focus:border-violet-400"
                />
              </div>

              <div className="flex flex-wrap gap-2">
                <select
                  value={statusFilter}
                  onChange={(event) => setStatusFilter(event.target.value)}
                  className="h-11 rounded-lg border border-slate-200 bg-white px-3 text-sm text-slate-600"
                >
                  <option>All Statuses</option>
                  <option>Active</option>
                  <option>Upcoming</option>
                  <option>Completed</option>
                </select>

                <select
                  value={semesterFilter}
                  onChange={(event) => setSemesterFilter(event.target.value)}
                  className="h-11 rounded-lg border border-slate-200 bg-white px-3 text-sm text-slate-600"
                >
                  <option>All Semesters</option>
                  {semesterOptions.map((semester) => (
                    <option key={semester}>{semester}</option>
                  ))}
                </select>

                <button
                  type="button"
                  onClick={clearFilters}
                  className="h-11 rounded-lg border border-slate-200 bg-white px-3 text-sm font-medium text-slate-600 hover:bg-slate-50"
                >
                  Clear
                </button>
              </div>
            </div>
          </div>

          <div className="overflow-x-auto">
            <table className="w-full min-w-[950px] text-left text-sm">
              <thead className="bg-slate-50 text-xs uppercase tracking-wide text-slate-500">
                <tr>
                  <th className="px-5 py-4 font-semibold">Academic Term</th>
                  <th className="px-4 py-4 font-semibold">Academic Year</th>
                  <th className="px-4 py-4 font-semibold">Semester</th>
                  <th className="px-4 py-4 font-semibold">Start Date</th>
                  <th className="px-4 py-4 font-semibold">End Date</th>
                  <th className="px-4 py-4 font-semibold">Status</th>
                  <th className="px-5 py-4 text-right font-semibold">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {filteredTerms.map((term) => (
                  <tr key={term.id} className="transition hover:bg-violet-50/30">
                    <td className="px-5 py-4">
                      <div className="flex items-center gap-3">
                        <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-violet-100 text-violet-700">
                          <CalendarRange className="h-5 w-5" />
                        </div>
                        <div>
                          <p className="font-semibold text-slate-800">{term.name}</p>
                          <p className="mt-1 text-xs text-slate-400">{term.id}</p>
                        </div>
                      </div>
                    </td>
                    <td className="px-4 py-4 font-medium text-slate-700">{term.academicYear}</td>
                    <td className="px-4 py-4 text-slate-600">{term.semester}</td>
                    <td className="px-4 py-4 text-slate-600">{formatDate(term.startDate)}</td>
                    <td className="px-4 py-4 text-slate-600">{formatDate(term.endDate)}</td>
                    <td className="px-4 py-4">
                      <span className={`rounded-full px-2.5 py-1.5 text-xs font-semibold ring-1 ring-inset ${statusStyles[term.status]}`}>
                        {term.status}
                      </span>
                    </td>
                    <td className="px-5 py-4">
                      <div className="flex justify-end gap-1">
                        <button
                          type="button"
                          title="View term"
                          onClick={() => {
                            setSelectedTerm(term);
                            setModal('view');
                          }}
                          className="rounded-lg p-2 text-slate-500 hover:bg-blue-50 hover:text-blue-700"
                        >
                          <Eye className="h-4 w-4" />
                        </button>
                        <button
                          type="button"
                          title="Edit term"
                          onClick={() => openEdit(term)}
                          className="rounded-lg p-2 text-slate-500 hover:bg-violet-50 hover:text-violet-700"
                        >
                          <Pencil className="h-4 w-4" />
                        </button>
                        <button
                          type="button"
                          title="Prepare rollover"
                          onClick={() => openRollover(term)}
                          className="rounded-lg p-2 text-slate-500 hover:bg-emerald-50 hover:text-emerald-700"
                        >
                          <RotateCcw className="h-4 w-4" />
                        </button>
                        <button
                          type="button"
                          title="Remove from preview"
                          onClick={() => deleteTerm(term)}
                          className="rounded-lg p-2 text-slate-500 hover:bg-rose-50 hover:text-rose-700"
                        >
                          <Trash2 className="h-4 w-4" />
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}

                {filteredTerms.length === 0 && (
                  <tr>
                    <td colSpan={7} className="px-5 py-14 text-center">
                      <CalendarRange className="mx-auto h-9 w-9 text-slate-300" />
                      <p className="mt-3 font-semibold text-slate-700">No academic terms found</p>
                      <p className="mt-1 text-sm text-slate-500">Try changing your filters or add a new term.</p>
                      <button
                        type="button"
                        onClick={clearFilters}
                        className="mt-3 text-sm font-semibold text-violet-700 hover:underline"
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
            <span>Local preview · No database changes made</span>
            <span>{filteredTerms.length} matching terms</span>
          </div>
        </section>

        <footer className="flex flex-col justify-between gap-2 border-t border-slate-200 py-4 text-xs text-slate-400 sm:flex-row">
          <span>MyGPM · Government Polytechnic Mumbai</span>
          <span>Academic Terms & Rollover · UI Preview</span>
        </footer>
      </div>

      {/* Dialogs */}
      {modal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/40 p-4">
          <div className="max-h-[90vh] w-full max-w-xl overflow-y-auto rounded-2xl bg-white p-6 shadow-2xl">
            <div className="flex items-start justify-between gap-3">
              <div>
                <p className="text-sm font-semibold text-violet-700">Academic Administration</p>
                <h2 className="mt-1 text-xl font-bold text-slate-900">
                  {modal === 'add'
                    ? 'Add Academic Term'
                    : modal === 'edit'
                      ? 'Edit Academic Term'
                      : modal === 'rollover'
                        ? 'Prepare Rollover Preview'
                        : 'Academic Term Details'}
                </h2>
                <p className="mt-1 text-sm text-slate-500">
                  Changes are limited to this local preview.
                </p>
              </div>
              <button
                type="button"
                onClick={() => setModal(null)}
                aria-label="Close dialog"
                className="rounded-lg p-2 text-slate-500 hover:bg-slate-100"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            {(modal === 'add' || modal === 'edit') && (
              <form onSubmit={handleSave} className="mt-6 space-y-4">
                <label className="block text-sm font-medium text-slate-700">
                  Term name
                  <select
                    required
                    value={form.name}
                    onChange={(event) => setForm({ ...form, name: event.target.value })}
                    className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 bg-white px-3 text-sm"
                  >
                    <option>Odd Term</option>
                    <option>Even Term</option>
                    <option>Summer Term</option>
                    <option>Winter Term</option>
                  </select>
                </label>

                <div className="grid gap-4 sm:grid-cols-2">
                  <label className="block text-sm font-medium text-slate-700">
                    Academic year
                    <input
                      required
                      value={form.academicYear}
                      onChange={(event) => setForm({ ...form, academicYear: event.target.value })}
                      placeholder="2027–28"
                      className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 px-3 text-sm"
                    />
                  </label>

                  <label className="block text-sm font-medium text-slate-700">
                    Semester
                    <select
                      required
                      value={form.semester}
                      onChange={(event) => setForm({ ...form, semester: event.target.value })}
                      className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 bg-white px-3 text-sm"
                    >
                      {semesterOptions.map((semester) => (
                        <option key={semester}>{semester}</option>
                      ))}
                    </select>
                  </label>

                  <label className="block text-sm font-medium text-slate-700">
                    Start date
                    <input
                      required
                      type="date"
                      value={form.startDate}
                      onChange={(event) => setForm({ ...form, startDate: event.target.value })}
                      className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 px-3 text-sm"
                    />
                  </label>

                  <label className="block text-sm font-medium text-slate-700">
                    End date
                    <input
                      required
                      type="date"
                      value={form.endDate}
                      min={form.startDate || undefined}
                      onChange={(event) => setForm({ ...form, endDate: event.target.value })}
                      className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 px-3 text-sm"
                    />
                  </label>
                </div>

                <label className="block text-sm font-medium text-slate-700">
                  Description
                  <textarea
                    rows={3}
                    value={form.description}
                    onChange={(event) => setForm({ ...form, description: event.target.value })}
                    placeholder="Add a short description..."
                    className="mt-1.5 w-full rounded-lg border border-slate-200 p-3 text-sm"
                  />
                </label>

                <div className="flex justify-end gap-2 border-t border-slate-100 pt-4">
                  <button
                    type="button"
                    onClick={() => setModal(null)}
                    className="rounded-lg border border-slate-200 px-4 py-2.5 text-sm font-semibold text-slate-600 hover:bg-slate-50"
                  >
                    Cancel
                  </button>
                  <button
                    type="submit"
                    className="inline-flex items-center gap-2 rounded-lg bg-violet-700 px-4 py-2.5 text-sm font-semibold text-white hover:bg-violet-800"
                  >
                    <Check className="h-4 w-4" />
                    {modal === 'edit' ? 'Save Changes' : 'Add Term'}
                  </button>
                </div>
              </form>
            )}

            {modal === 'rollover' && selectedTerm && (
              <div className="mt-6">
                <div className="rounded-xl border border-violet-100 bg-violet-50 p-4">
                  <p className="text-xs font-semibold uppercase tracking-wide text-violet-700">Source term</p>
                  <p className="mt-2 font-bold text-slate-900">
                    {selectedTerm.name} · {selectedTerm.academicYear}
                  </p>
                  <p className="mt-1 text-sm text-slate-600">
                    {selectedTerm.semester} · {selectedTerm.studentCount} illustrative student records
                  </p>
                </div>

                <div className="my-5 flex justify-center">
                  <div className="flex h-10 w-10 items-center justify-center rounded-full bg-blue-100 text-blue-700">
                    <ArrowLeftRight className="h-5 w-5" />
                  </div>
                </div>

                <label className="block text-sm font-medium text-slate-700">
                  Target academic year
                  <select
                    value={rolloverTarget}
                    onChange={(event) => setRolloverTarget(event.target.value)}
                    className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 bg-white px-3 text-sm"
                  >
                    <option>2026–27</option>
                    <option>2027–28</option>
                    <option>2028–29</option>
                    <option>2029–30</option>
                  </select>
                </label>

                <div className="mt-4 flex items-start gap-2 rounded-lg border border-amber-200 bg-amber-50 p-3 text-xs leading-5 text-amber-900">
                  <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" />
                  This creates a new term in the local preview only. It will not promote students or modify real academic records.
                </div>

                <div className="mt-5 flex justify-end gap-2">
                  <button
                    type="button"
                    onClick={() => setModal(null)}
                    className="rounded-lg border border-slate-200 px-4 py-2.5 text-sm font-semibold text-slate-600 hover:bg-slate-50"
                  >
                    Cancel
                  </button>
                  <button
                    type="button"
                    onClick={handleRollover}
                    className="inline-flex items-center gap-2 rounded-lg bg-violet-700 px-4 py-2.5 text-sm font-semibold text-white hover:bg-violet-800"
                  >
                    <RotateCcw className="h-4 w-4" />
                    Create Preview
                  </button>
                </div>
              </div>
            )}

            {modal === 'view' && selectedTerm && (
              <div className="mt-6 space-y-3">
                {[
                  ['Term ID', selectedTerm.id],
                  ['Term name', selectedTerm.name],
                  ['Academic year', selectedTerm.academicYear],
                  ['Semester', selectedTerm.semester],
                  ['Start date', formatDate(selectedTerm.startDate)],
                  ['End date', formatDate(selectedTerm.endDate)],
                  ['Student count', String(selectedTerm.studentCount)],
                  ['Description', selectedTerm.description],
                  ['Status', selectedTerm.status],
                ].map(([label, value]) => (
                  <div key={label} className="flex flex-col gap-1 rounded-xl bg-slate-50 p-3 sm:flex-row sm:items-center sm:justify-between">
                    <span className="text-sm text-slate-500">{label}</span>
                    <span className="break-words text-sm font-semibold text-slate-800 sm:text-right">{value}</span>
                  </div>
                ))}

                <div className="flex justify-end pt-3">
                  <button
                    type="button"
                    onClick={() => setModal(null)}
                    className="rounded-lg bg-violet-700 px-5 py-2.5 text-sm font-semibold text-white hover:bg-violet-800"
                  >
                    Close
                  </button>
                </div>
              </div>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
