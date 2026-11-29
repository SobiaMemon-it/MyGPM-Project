
import { useMemo, useState, type FormEvent } from 'react';
import {
  Users,
  UserPlus,
  ShieldCheck,
  Shield,
  Search,
  Plus,
  X,
  Pencil,
  Trash2,
  Check,
  LockKeyhole,
  Bell,
  CalendarCheck,
  FileText,
  BookOpen,
  ClipboardList,
  Eye,
  Settings2,
  CheckCircle2,
  AlertTriangle,
  ChevronRight,
  GraduationCap,
  SlidersHorizontal,
  UserRoundCog,
  RotateCcw,
  Info,
  Save,
  Ban,
  Unlock,
} from 'lucide-react';

type PermissionKey =
  | 'viewStudents'
  | 'viewAttendance'
  | 'startAttendance'
  | 'editAttendance'
  | 'uploadNotices'
  | 'manageNotices'
  | 'uploadNotes'
  | 'manageTimetable'
  | 'viewReports'
  | 'manageCurriculum';

type Permissions = Record<PermissionKey, boolean>;
type Preset = 'all' | 'attendance' | 'notices' | 'read' | 'none';

type CRRecord = {
  id: string;
  name: string;
  enrollment: string;
  semester: string;
  division: string;
  shift: string;
  subjects: string[];
  permissions: Permissions;
};

const permissionDefinitions: {
  key: PermissionKey;
  title: string;
  description: string;
  category: string;
  icon: typeof Eye;
  color: string;
}[] = [
  {
    key: 'viewStudents',
    title: 'View student directory',
    description: 'View student names and basic academic details.',
    category: 'Student Access',
    icon: Users,
    color: 'bg-blue-100 text-blue-700',
  },
  {
    key: 'viewAttendance',
    title: 'View attendance',
    description: 'View class attendance and attendance summaries.',
    category: 'Attendance',
    icon: Eye,
    color: 'bg-cyan-100 text-cyan-700',
  },
  {
    key: 'startAttendance',
    title: 'Start attendance session',
    description: 'Start a new attendance session for the assigned class.',
    category: 'Attendance',
    icon: CalendarCheck,
    color: 'bg-emerald-100 text-emerald-700',
  },
  {
    key: 'editAttendance',
    title: 'Mark or edit attendance',
    description: 'Mark attendance or edit records where permitted.',
    category: 'Attendance',
    icon: ClipboardList,
    color: 'bg-violet-100 text-violet-700',
  },
  {
    key: 'uploadNotices',
    title: 'Upload notices',
    description: 'Submit notices or circulars for teacher review.',
    category: 'Notices & Resources',
    icon: Bell,
    color: 'bg-amber-100 text-amber-700',
  },
  {
    key: 'manageNotices',
    title: 'Publish or delete notices',
    description: 'Publish, edit or remove notices. Give this carefully.',
    category: 'Notices & Resources',
    icon: FileText,
    color: 'bg-rose-100 text-rose-700',
  },
  {
    key: 'uploadNotes',
    title: 'Upload notes and resources',
    description: 'Add notes, study materials or previous papers.',
    category: 'Notices & Resources',
    icon: BookOpen,
    color: 'bg-indigo-100 text-indigo-700',
  },
  {
    key: 'manageTimetable',
    title: 'Manage timetable',
    description: 'Propose or edit timetable entries for the class.',
    category: 'Academic Operations',
    icon: CalendarCheck,
    color: 'bg-orange-100 text-orange-700',
  },
  {
    key: 'viewReports',
    title: 'View class reports',
    description: 'View class-level attendance and academic summaries.',
    category: 'Academic Operations',
    icon: ClipboardList,
    color: 'bg-teal-100 text-teal-700',
  },
  {
    key: 'manageCurriculum',
    title: 'Update curriculum checklist',
    description: 'Update the class progress checklist for syllabus coverage.',
    category: 'Academic Operations',
    icon: CheckCircle2,
    color: 'bg-purple-100 text-purple-700',
  },
];

const allOff: Permissions = {
  viewStudents: false,
  viewAttendance: false,
  startAttendance: false,
  editAttendance: false,
  uploadNotices: false,
  manageNotices: false,
  uploadNotes: false,
  manageTimetable: false,
  viewReports: false,
  manageCurriculum: false,
};

function presetPermissions(preset: Preset): Permissions {
  const result = { ...allOff };

  if (preset === 'all') {
    for (const key of Object.keys(result) as PermissionKey[]) result[key] = true;
  }

  if (preset === 'attendance') {
    result.viewAttendance = true;
    result.startAttendance = true;
    result.editAttendance = true;
    result.viewReports = true;
  }

  if (preset === 'notices') {
    result.uploadNotices = true;
    result.uploadNotes = true;
    result.viewStudents = true;
  }

  if (preset === 'read') {
    result.viewStudents = true;
    result.viewAttendance = true;
    result.viewReports = true;
  }

  return result;
}

const initialCRs: CRRecord[] = [
  {
    id: 'CR-001',
    name: 'Aarav Sharma',
    enrollment: 'EN25IT001',
    semester: 'Semester 5',
    division: 'A',
    shift: 'First Shift',
    subjects: ['Network Information & Security', 'Web Development'],
    permissions: presetPermissions('attendance'),
  },
  {
    id: 'CR-002',
    name: 'Ananya Patel',
    enrollment: 'EN25IT002',
    semester: 'Semester 5',
    division: 'A',
    shift: 'Second Shift',
    subjects: ['Database Management'],
    permissions: presetPermissions('notices'),
  },
  {
    id: 'CR-003',
    name: 'Sara Khan',
    enrollment: 'EN25IT005',
    semester: 'Semester 4',
    division: 'B',
    shift: 'First Shift',
    subjects: ['Operating Systems'],
    permissions: presetPermissions('read'),
  },
];

const semesterOptions = [
  'Semester 1',
  'Semester 2',
  'Semester 3',
  'Semester 4',
  'Semester 5',
  'Semester 6',
];

const subjectOptions = [
  'Network Information & Security',
  'Web Development',
  'Database Management',
  'Operating Systems',
  'Computer Networks',
  'Python Programming',
  'Software Engineering',
  'Cybersecurity Fundamentals',
];

const presetLabels: { value: Preset; label: string; description: string; color: string }[] = [
  { value: 'all', label: 'All Permissions', description: 'Enable every listed CR permission.', color: 'border-rose-200 bg-rose-50 text-rose-800' },
  { value: 'attendance', label: 'Attendance Only', description: 'Attendance actions and class reports.', color: 'border-emerald-200 bg-emerald-50 text-emerald-800' },
  { value: 'notices', label: 'Notices & Notes', description: 'Submit notices and upload study materials.', color: 'border-amber-200 bg-amber-50 text-amber-800' },
  { value: 'read', label: 'Read Only', description: 'View basic student, attendance and report data.', color: 'border-blue-200 bg-blue-50 text-blue-800' },
  { value: 'none', label: 'No Permissions', description: 'Disable all CR permissions.', color: 'border-slate-200 bg-slate-50 text-slate-700' },
];

const avatarColors = [
  'bg-blue-100 text-blue-700',
  'bg-violet-100 text-violet-700',
  'bg-emerald-100 text-emerald-700',
  'bg-amber-100 text-amber-700',
  'bg-rose-100 text-rose-700',
  'bg-cyan-100 text-cyan-700',
];

function initials(name: string) {
  return name
    .trim()
    .split(/\s+/)
    .map((part) => part[0])
    .join('')
    .slice(0, 2)
    .toUpperCase();
}

export function CRManagementPage() {
  const [crs, setCRs] = useState<CRRecord[]>(initialCRs);
  const [search, setSearch] = useState('');
  const [semesterFilter, setSemesterFilter] = useState('All Semesters');
  const [shiftFilter, setShiftFilter] = useState('All Shifts');
  const [divisionFilter, setDivisionFilter] = useState('All Divisions');
  const [selectedCR, setSelectedCR] = useState<CRRecord | null>(null);
  const [modal, setModal] = useState<'add' | 'permissions' | 'subjects' | null>(null);
  const [form, setForm] = useState({
    name: '',
    enrollment: '',
    semester: 'Semester 5',
    division: 'A',
    shift: 'First Shift',
  });
  const [draftPermissions, setDraftPermissions] = useState<Permissions>({ ...allOff });
  const [subjectDraft, setSubjectDraft] = useState<string[]>([]);
  const [subjectToAdd, setSubjectToAdd] = useState(subjectOptions[0]);
  const [message, setMessage] = useState('');
  const [messageType, setMessageType] = useState<'success' | 'error' | 'info'>('info');
  const [activeCategory, setActiveCategory] = useState('All Permissions');
  const [showAllPermissions, setShowAllPermissions] = useState(false);

  const filteredCRs = useMemo(() => {
    const query = search.trim().toLowerCase();

    return crs.filter((cr) => {
      const matchesSearch = [cr.name, cr.enrollment, cr.semester, cr.division]
        .some((value) => value.toLowerCase().includes(query));

      return (
        matchesSearch &&
        (semesterFilter === 'All Semesters' || cr.semester === semesterFilter) &&
        (shiftFilter === 'All Shifts' || cr.shift === shiftFilter) &&
        (divisionFilter === 'All Divisions' || cr.division === divisionFilter)
      );
    });
  }, [crs, search, semesterFilter, shiftFilter, divisionFilter]);

  const permissionCount = (cr: CRRecord) =>
    Object.values(cr.permissions).filter(Boolean).length;

  const totalGranted = crs.reduce((sum, cr) => sum + permissionCount(cr), 0);
  const allPermissionsCount = crs.length * permissionDefinitions.length;
  const mostPrivileged = crs.filter((cr) => permissionCount(cr) >= 8).length;
  const noPermissionsCount = crs.filter((cr) => permissionCount(cr) === 0).length;
  const categories = ['All Permissions', ...new Set(permissionDefinitions.map((permission) => permission.category))];

  const displayedPermissions = permissionDefinitions.filter(
    (permission) => activeCategory === 'All Permissions' || permission.category === activeCategory
  );

  function notify(text: string, type: 'success' | 'error' | 'info' = 'info') {
    setMessage(text);
    setMessageType(type);
  }

  function openPermissions(cr: CRRecord) {
    setSelectedCR(cr);
    setDraftPermissions({ ...cr.permissions });
    setActiveCategory('All Permissions');
    setModal('permissions');
  }

  function savePermissions() {
    if (!selectedCR) return;

    setCRs((current) =>
      current.map((cr) =>
        cr.id === selectedCR.id ? { ...cr, permissions: { ...draftPermissions } } : cr
      )
    );

    setSelectedCR({ ...selectedCR, permissions: { ...draftPermissions } });
    setModal(null);
    notify(`Permissions updated for ${selectedCR.name} in the local preview.`, 'success');
  }

  function applyPreset(preset: Preset) {
    setDraftPermissions(presetPermissions(preset));
  }

  function addCR(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();

    const name = form.name.trim();
    const enrollment = form.enrollment.trim();

    if (name.split(/\s+/).length < 2) {
      notify('Enter the CR’s full name.', 'error');
      return;
    }

    if (crs.some((cr) => cr.enrollment.toLowerCase() === enrollment.toLowerCase())) {
      notify('That enrollment number is already assigned as a CR.', 'error');
      return;
    }

    if (crs.some((cr) =>
      cr.semester === form.semester &&
      cr.division === form.division &&
      cr.shift === form.shift
    )) {
      if (!window.confirm('A CR is already assigned to this semester, division and shift. Add another anyway?')) {
        return;
      }
    }

    const newCR: CRRecord = {
      id: `CR-${Date.now().toString().slice(-6)}`,
      name,
      enrollment,
      semester: form.semester,
      division: form.division,
      shift: form.shift,
      subjects: [],
      permissions: presetPermissions('none'),
    };

    setCRs((current) => [...current, newCR]);
    setModal(null);
    setForm({
      name: '',
      enrollment: '',
      semester: 'Semester 5',
      division: 'A',
      shift: 'First Shift',
    });
    notify(`${name} added as a CR with no permissions by default.`, 'success');
  }

  function removeCR(cr: CRRecord) {
    if (!window.confirm(`Remove ${cr.name} as CR from this local preview?`)) return;

    setCRs((current) => current.filter((item) => item.id !== cr.id));
    if (selectedCR?.id === cr.id) {
      setSelectedCR(null);
      setModal(null);
    }
    notify(`${cr.name} removed from the local preview.`, 'success');
  }

  function openSubjects(cr: CRRecord) {
    setSelectedCR(cr);
    setSubjectDraft([...cr.subjects]);
    setSubjectToAdd(subjectOptions.find((subject) => !cr.subjects.includes(subject)) ?? subjectOptions[0]);
    setModal('subjects');
  }

  function addSubject() {
    if (!selectedCR) return;
    if (subjectDraft.includes(subjectToAdd)) {
      notify('That subject is already assigned.', 'error');
      return;
    }
    setSubjectDraft((current) => [...current, subjectToAdd]);
  }

  function saveSubjects() {
    if (!selectedCR) return;
    setCRs((current) =>
      current.map((cr) =>
        cr.id === selectedCR.id ? { ...cr, subjects: [...subjectDraft] } : cr
      )
    );
    setSelectedCR({ ...selectedCR, subjects: [...subjectDraft] });
    setModal(null);
    notify(`Subject assignments updated for ${selectedCR.name}.`, 'success');
  }

  function resetPreview() {
    if (!window.confirm('Reset CR assignments and permissions to the original sample data?')) return;
    setCRs(initialCRs);
    setSearch('');
    setSemesterFilter('All Semesters');
    setShiftFilter('All Shifts');
    setDivisionFilter('All Divisions');
    setSelectedCR(null);
    setModal(null);
    notify('CR management preview reset.', 'success');
  }

  function exportCRs() {
    const rows = [
      ['CR Name', 'Enrollment', 'Semester', 'Division', 'Shift', 'Subjects', 'Granted Permissions'],
      ...filteredCRs.map((cr) => [
        cr.name,
        cr.enrollment,
        cr.semester,
        cr.division,
        cr.shift,
        cr.subjects.join('; '),
        permissionDefinitions
          .filter((permission) => cr.permissions[permission.key])
          .map((permission) => permission.title)
          .join('; '),
      ]),
    ];

    const csv = rows
      .map((row) => row.map((value) => `"${value.replace(/"/g, '""')}"`).join(','))
      .join('\r\n');

    const url = URL.createObjectURL(new Blob(['\uFEFF' + csv], { type: 'text/csv;charset=utf-8;' }));
    const link = document.createElement('a');
    link.href = url;
    link.download = 'mygpm-cr-permissions-preview.csv';
    link.click();
    URL.revokeObjectURL(url);
    notify('CR list and permission summary exported to CSV.', 'success');
  }

  return (
    <div className="min-h-screen bg-[#f5f7fc] px-4 py-6 sm:px-6 lg:px-8">
      <div className="mx-auto max-w-[1500px] space-y-6">

        {/* Header */}
        <header className="flex flex-col justify-between gap-4 lg:flex-row lg:items-end">
          <div>
            <p className="text-sm font-semibold text-violet-700">Academic Operations</p>
            <h1 className="mt-1 text-3xl font-bold tracking-tight text-slate-900">
              CR Role Management
            </h1>
            <p className="mt-2 max-w-2xl text-sm leading-6 text-slate-500">
              Assign class representatives, manage subject responsibilities and control every permission.
            </p>
          </div>

          <div className="flex flex-wrap gap-2">
            <button
              type="button"
              onClick={exportCRs}
              className="inline-flex items-center gap-2 rounded-lg border border-slate-200 bg-white px-4 py-2.5 text-sm font-semibold text-slate-700 hover:bg-slate-50"
            >
              <ClipboardList className="h-4 w-4" />
              Export CR List
            </button>
            <button
              type="button"
              onClick={() => setModal('add')}
              className="inline-flex items-center gap-2 rounded-lg bg-violet-700 px-4 py-2.5 text-sm font-semibold text-white shadow-sm hover:bg-violet-800"
            >
              <UserPlus className="h-4 w-4" />
              Assign New CR
            </button>
          </div>
        </header>

        <div className="flex items-start gap-3 rounded-xl border border-violet-200 bg-violet-50 px-4 py-3.5 text-sm text-violet-900">
          <Info className="mt-0.5 h-5 w-5 shrink-0" />
          <div>
            <p className="font-semibold">Teacher-controlled access</p>
            <p className="mt-0.5 leading-5 text-violet-800">
              New CRs start with no permissions. These controls are a frontend preview: changes are local
              only and do not enforce security in Supabase. Real permissions must also be enforced by the backend.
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

        {/* Analytics cards */}
        <section className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
          {[
            {
              title: 'Assigned CRs',
              value: crs.length,
              subtitle: 'Across all sample classes',
              icon: Users,
              bg: 'from-blue-50 to-white',
              border: 'border-blue-100',
              iconStyle: 'bg-blue-100 text-blue-700',
              bar: 'bg-blue-500',
              percent: 100,
            },
            {
              title: 'Permissions Granted',
              value: totalGranted,
              subtitle: `Out of ${allPermissionsCount} possible grants`,
              icon: ShieldCheck,
              bg: 'from-emerald-50 to-white',
              border: 'border-emerald-100',
              iconStyle: 'bg-emerald-100 text-emerald-700',
              bar: 'bg-emerald-500',
              percent: allPermissionsCount ? (totalGranted / allPermissionsCount) * 100 : 0,
            },
            {
              title: 'High Access CRs',
              value: mostPrivileged,
              subtitle: '8 or more permissions enabled',
              icon: LockKeyhole,
              bg: 'from-amber-50 to-white',
              border: 'border-amber-100',
              iconStyle: 'bg-amber-100 text-amber-700',
              bar: 'bg-amber-500',
              percent: crs.length ? (mostPrivileged / crs.length) * 100 : 0,
            },
            {
              title: 'No Access',
              value: noPermissionsCount,
              subtitle: 'CRs with every permission disabled',
              icon: Ban,
              bg: 'from-rose-50 to-white',
              border: 'border-rose-100',
              iconStyle: 'bg-rose-100 text-rose-700',
              bar: 'bg-rose-500',
              percent: crs.length ? (noPermissionsCount / crs.length) * 100 : 0,
            },
          ].map((card) => {
            const Icon = card.icon;

            return (
              <article
                key={card.title}
                className={`rounded-2xl border bg-gradient-to-br ${card.bg} ${card.border} p-5 shadow-sm transition hover:-translate-y-0.5 hover:shadow-md`}
              >
                <div className="flex items-start justify-between gap-3">
                  <div className={`flex h-11 w-11 items-center justify-center rounded-xl ${card.iconStyle}`}>
                    <Icon className="h-5 w-5" />
                  </div>
                  <span className="rounded-full bg-white/80 px-2.5 py-1 text-xs font-semibold text-slate-500">
                    Preview
                  </span>
                </div>
                <p className="mt-4 text-sm font-medium text-slate-500">{card.title}</p>
                <p className="mt-1 text-3xl font-bold text-slate-900">{card.value}</p>
                <p className="mt-1 text-xs text-slate-500">{card.subtitle}</p>
                <div className="mt-4 h-1.5 overflow-hidden rounded-full bg-slate-200/70">
                  <div className={`h-full rounded-full ${card.bar}`} style={{ width: `${card.percent}%` }} />
                </div>
              </article>
            );
          })}
        </section>

        {/* Permission overview */}
        <section className="grid gap-5 xl:grid-cols-5">
          <article className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6 xl:col-span-3">
            <div className="flex items-center gap-3">
              <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-indigo-100 text-indigo-700">
                <SlidersHorizontal className="h-5 w-5" />
              </div>
              <div>
                <h2 className="font-bold text-slate-900">Permission coverage</h2>
                <p className="mt-1 text-xs text-slate-500">Enabled grants across the CR team</p>
              </div>
            </div>

            <div className="mt-6 space-y-4">
              {[
                { title: 'Student Access', keys: ['viewStudents'] as PermissionKey[], color: '#3b82f6' },
                { title: 'Attendance', keys: ['viewAttendance', 'startAttendance', 'editAttendance'] as PermissionKey[], color: '#10b981' },
                { title: 'Notices & Resources', keys: ['uploadNotices', 'manageNotices', 'uploadNotes'] as PermissionKey[], color: '#f59e0b' },
                { title: 'Academic Operations', keys: ['manageTimetable', 'viewReports', 'manageCurriculum'] as PermissionKey[], color: '#8b5cf6' },
              ].map((group) => {
                const total = crs.length * group.keys.length;
                const granted = crs.reduce(
                  (sum, cr) => sum + group.keys.filter((key) => cr.permissions[key]).length,
                  0
                );
                const coverage = total ? Math.round((granted / total) * 100) : 0;

                return (
                  <div key={group.title}>
                    <div className="mb-1.5 flex items-center justify-between gap-3">
                      <span className="text-xs font-medium text-slate-600">{group.title}</span>
                      <span className="text-xs font-bold text-slate-800">{coverage}%</span>
                    </div>
                    <div className="h-3 overflow-hidden rounded-full bg-slate-100">
                      <div
                        className="h-full rounded-full transition-all duration-500"
                        style={{ width: `${coverage}%`, backgroundColor: group.color }}
                      />
                    </div>
                    <p className="mt-1 text-[11px] text-slate-400">{granted} of {total} possible grants</p>
                  </div>
                );
              })}
            </div>
          </article>

          <article className="overflow-hidden rounded-2xl bg-gradient-to-br from-[#4c1d95] via-[#6d28d9] to-[#a855f7] p-6 text-white shadow-lg shadow-violet-200/50 xl:col-span-2">
            <div className="flex items-center gap-3">
              <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-white/15">
                <Shield className="h-5 w-5" />
              </div>
              <div>
                <h2 className="font-bold">Access control centre</h2>
                <p className="mt-1 text-xs text-violet-100">Permission presets at a glance</p>
              </div>
            </div>

            <div className="mt-6 space-y-3">
              {presetLabels.map((preset) => (
                <button
                  key={preset.value}
                  type="button"
                  onClick={() => {
                    if (!crs.length) {
                      notify('Add a CR before editing permissions.', 'error');
                      return;
                    }
                    const first = crs[0];
                    setSelectedCR(first);
                    setDraftPermissions(presetPermissions(preset.value));
                    setActiveCategory('All Permissions');
                    setModal('permissions');
                  }}
                  className="flex w-full items-center justify-between gap-3 rounded-xl border border-white/15 bg-white/10 px-3 py-3 text-left transition hover:bg-white/20"
                >
                  <span>
                    <span className="block text-sm font-semibold">{preset.label}</span>
                    <span className="mt-0.5 block text-[11px] leading-4 text-violet-100">{preset.description}</span>
                  </span>
                  <ChevronRight className="h-4 w-4 shrink-0" />
                </button>
              ))}
            </div>
            <p className="mt-4 text-xs leading-5 text-violet-100">
              Selecting a preset opens the editor for the first CR. Review the selected CR before saving.
            </p>
          </article>
        </section>

        {/* CR directory */}
        <section className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm">
          <div className="border-b border-slate-100 p-5 sm:p-6">
            <div className="flex flex-col justify-between gap-4 lg:flex-row lg:items-center">
              <div>
                <h2 className="text-lg font-bold text-slate-900">Class representatives</h2>
                <p className="mt-1 text-sm text-slate-500">
                  Assign CRs, edit permissions, manage subjects and revoke access.
                </p>
              </div>
              <button
                type="button"
                onClick={resetPreview}
                className="inline-flex items-center gap-2 self-start rounded-lg border border-slate-200 px-3 py-2.5 text-sm font-medium text-slate-600 hover:bg-slate-50"
              >
                <RotateCcw className="h-4 w-4" />
                Reset Preview
              </button>
            </div>

            <div className="mt-5 grid gap-3 lg:grid-cols-[1fr_auto_auto_auto]">
              <div className="relative">
                <Search className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
                <input
                  value={search}
                  onChange={(event) => setSearch(event.target.value)}
                  placeholder="Search CR name, enrollment or semester..."
                  className="h-11 w-full rounded-lg border border-slate-200 pl-10 pr-3 text-sm outline-none focus:border-violet-400"
                />
              </div>
              <select
                value={semesterFilter}
                onChange={(event) => setSemesterFilter(event.target.value)}
                className="h-11 rounded-lg border border-slate-200 bg-white px-3 text-sm text-slate-600"
              >
                <option>All Semesters</option>
                {semesterOptions.map((semester) => <option key={semester}>{semester}</option>)}
              </select>
              <select
                value={shiftFilter}
                onChange={(event) => setShiftFilter(event.target.value)}
                className="h-11 rounded-lg border border-slate-200 bg-white px-3 text-sm text-slate-600"
              >
                <option>All Shifts</option>
                <option>First Shift</option>
                <option>Second Shift</option>
              </select>
              <select
                value={divisionFilter}
                onChange={(event) => setDivisionFilter(event.target.value)}
                className="h-11 rounded-lg border border-slate-200 bg-white px-3 text-sm text-slate-600"
              >
                <option>All Divisions</option>
                <option>A</option>
                <option>B</option>
                <option>C</option>
              </select>
            </div>
          </div>

          <div className="overflow-x-auto">
            <table className="w-full min-w-[1000px] text-left text-sm">
              <thead className="bg-slate-50 text-xs uppercase tracking-wide text-slate-500">
                <tr>
                  <th className="px-5 py-4 font-semibold">Representative</th>
                  <th className="px-4 py-4 font-semibold">Class Assignment</th>
                  <th className="px-4 py-4 font-semibold">Subjects</th>
                  <th className="px-4 py-4 font-semibold">Access Level</th>
                  <th className="px-5 py-4 text-right font-semibold">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {filteredCRs.map((cr, index) => {
                  const count = permissionCount(cr);
                  const percent = Math.round((count / permissionDefinitions.length) * 100);

                  return (
                    <tr key={cr.id} className="transition hover:bg-violet-50/30">
                      <td className="px-5 py-4">
                        <div className="flex items-center gap-3">
                          <div className={`flex h-11 w-11 shrink-0 items-center justify-center rounded-xl text-sm font-bold ${avatarColors[index % avatarColors.length]}`}>
                            {initials(cr.name)}
                          </div>
                          <div>
                            <p className="font-semibold text-slate-800">{cr.name}</p>
                            <p className="mt-1 text-xs text-slate-500">{cr.enrollment}</p>
                            <span className="mt-1.5 inline-flex rounded-full bg-violet-50 px-2 py-0.5 text-[10px] font-semibold text-violet-700">
                              Class Representative
                            </span>
                          </div>
                        </div>
                      </td>

                      <td className="px-4 py-4">
                        <p className="font-semibold text-slate-700">{cr.semester}</p>
                        <p className="mt-1 text-xs text-slate-500">{cr.shift} · Division {cr.division}</p>
                      </td>

                      <td className="px-4 py-4">
                        <div className="flex max-w-[230px] flex-wrap gap-1.5">
                          {cr.subjects.length ? cr.subjects.map((subject) => (
                            <span key={subject} className="rounded-md bg-slate-100 px-2 py-1 text-[10px] font-medium text-slate-600">
                              {subject}
                            </span>
                          )) : (
                            <span className="text-xs text-slate-400">No subjects assigned</span>
                          )}
                        </div>
                        <button
                          type="button"
                          onClick={() => openSubjects(cr)}
                          className="mt-2 text-xs font-semibold text-violet-700 hover:underline"
                        >
                          Manage subjects
                        </button>
                      </td>

                      <td className="px-4 py-4">
                        <div className="flex items-center justify-between gap-3">
                          <span className="text-sm font-bold text-slate-800">{count}/{permissionDefinitions.length}</span>
                          <span className={`rounded-full px-2 py-1 text-[10px] font-semibold ${
                            count === 0
                              ? 'bg-slate-100 text-slate-600'
                              : count >= 8
                                ? 'bg-amber-50 text-amber-700'
                                : 'bg-emerald-50 text-emerald-700'
                          }`}>
                            {count === 0 ? 'No Access' : count >= 8 ? 'High Access' : 'Limited'}
                          </span>
                        </div>
                        <div className="mt-2 h-2 w-36 overflow-hidden rounded-full bg-slate-100">
                          <div
                            className={`h-full rounded-full ${count >= 8 ? 'bg-amber-500' : count === 0 ? 'bg-slate-300' : 'bg-emerald-500'}`}
                            style={{ width: `${percent}%` }}
                          />
                        </div>
                        <p className="mt-1 text-[10px] text-slate-400">{percent}% of available permissions</p>
                      </td>

                      <td className="px-5 py-4">
                        <div className="flex justify-end gap-1">
                          <button
                            type="button"
                            title="Edit permissions"
                            onClick={() => openPermissions(cr)}
                            className="inline-flex items-center gap-1.5 rounded-lg bg-violet-50 px-2.5 py-2 text-xs font-semibold text-violet-700 hover:bg-violet-100"
                          >
                            <Settings2 className="h-4 w-4" />
                            Permissions
                          </button>
                          <button
                            type="button"
                            title="Remove CR"
                            onClick={() => removeCR(cr)}
                            className="rounded-lg p-2 text-slate-500 hover:bg-rose-50 hover:text-rose-700"
                          >
                            <Trash2 className="h-4 w-4" />
                          </button>
                        </div>
                      </td>
                    </tr>
                  );
                })}

                {filteredCRs.length === 0 && (
                  <tr>
                    <td colSpan={5} className="px-5 py-14 text-center">
                      <Users className="mx-auto h-9 w-9 text-slate-300" />
                      <p className="mt-3 font-semibold text-slate-700">No CRs found</p>
                      <p className="mt-1 text-sm text-slate-500">Try another search or change the filters.</p>
                      <button
                        type="button"
                        onClick={() => {
                          setSearch('');
                          setSemesterFilter('All Semesters');
                          setShiftFilter('All Shifts');
                          setDivisionFilter('All Divisions');
                        }}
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
            <span>CR Management · Local preview</span>
            <span>{filteredCRs.length} representative(s) displayed</span>
          </div>
        </section>

        {/* Permission reference cards */}
        <section>
          <div className="mb-4">
            <h2 className="text-lg font-bold text-slate-900">Permission reference</h2>
            <p className="mt-1 text-sm text-slate-500">What each permission allows a class representative to do.</p>
          </div>
          <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-3">
            {permissionDefinitions.map((permission) => {
              const Icon = permission.icon;
              const enabledCount = crs.filter((cr) => cr.permissions[permission.key]).length;

              return (
                <article key={permission.key} className="rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
                  <div className="flex items-start justify-between gap-3">
                    <div className={`flex h-10 w-10 items-center justify-center rounded-xl ${permission.color}`}>
                      <Icon className="h-5 w-5" />
                    </div>
                    <span className="rounded-full bg-slate-100 px-2.5 py-1 text-[10px] font-semibold text-slate-600">
                      {enabledCount}/{crs.length} CRs
                    </span>
                  </div>
                  <p className="mt-4 text-sm font-semibold text-slate-800">{permission.title}</p>
                  <p className="mt-1 text-xs leading-5 text-slate-500">{permission.description}</p>
                  <p className="mt-3 text-[10px] font-semibold uppercase tracking-wide text-slate-400">
                    {permission.category}
                  </p>
                </article>
              );
            })}
          </div>
        </section>

        <footer className="flex flex-col justify-between gap-2 border-t border-slate-200 py-4 text-xs text-slate-400 sm:flex-row">
          <span>MyGPM · Government Polytechnic Mumbai</span>
          <span>CR Role Management · UI Preview</span>
        </footer>
      </div>

      {/* Assign new CR */}
      {modal === 'add' && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/40 p-4">
          <div className="max-h-[92vh] w-full max-w-xl overflow-y-auto rounded-2xl bg-white p-6 shadow-2xl">
            <div className="flex items-start justify-between gap-3">
              <div>
                <p className="text-sm font-semibold text-violet-700">Class Representative</p>
                <h2 className="mt-1 text-xl font-bold text-slate-900">Assign a new CR</h2>
                <p className="mt-1 text-sm text-slate-500">New representatives receive no permissions by default.</p>
              </div>
              <button type="button" onClick={() => setModal(null)} aria-label="Close form" className="rounded-lg p-2 text-slate-500 hover:bg-slate-100">
                <X className="h-5 w-5" />
              </button>
            </div>

            <form onSubmit={addCR} className="mt-6 space-y-4">
              <label className="block text-sm font-medium text-slate-700">
                Full name *
                <input
                  required
                  minLength={2}
                  value={form.name}
                  onChange={(event) => setForm({ ...form, name: event.target.value })}
                  placeholder="Student full name"
                  className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 px-3 text-sm outline-none focus:border-violet-400"
                />
              </label>

              <label className="block text-sm font-medium text-slate-700">
                Enrollment number *
                <input
                  required
                  value={form.enrollment}
                  onChange={(event) => setForm({ ...form, enrollment: event.target.value })}
                  placeholder="EN26IT001"
                  className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 px-3 text-sm outline-none focus:border-violet-400"
                />
              </label>

              <div className="grid gap-4 sm:grid-cols-2">
                <label className="text-sm font-medium text-slate-700">
                  Semester
                  <select value={form.semester} onChange={(event) => setForm({ ...form, semester: event.target.value })} className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 bg-white px-3 text-sm">
                    {semesterOptions.map((item) => <option key={item}>{item}</option>)}
                  </select>
                </label>
                <label className="text-sm font-medium text-slate-700">
                  Shift
                  <select value={form.shift} onChange={(event) => setForm({ ...form, shift: event.target.value })} className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 bg-white px-3 text-sm">
                    <option>First Shift</option>
                    <option>Second Shift</option>
                  </select>
                </label>
                <label className="text-sm font-medium text-slate-700">
                  Division
                  <select value={form.division} onChange={(event) => setForm({ ...form, division: event.target.value })} className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 bg-white px-3 text-sm">
                    <option>A</option>
                    <option>B</option>
                    <option>C</option>
                  </select>
                </label>
              </div>

              <div className="rounded-xl border border-amber-200 bg-amber-50 p-3 text-xs leading-5 text-amber-800">
                <LockKeyhole className="mr-1 inline h-4 w-4" />
                No access is granted automatically. Configure permissions separately after assigning the CR.
              </div>

              <div className="flex justify-end gap-2 border-t border-slate-100 pt-4">
                <button type="button" onClick={() => setModal(null)} className="rounded-lg border border-slate-200 px-4 py-2.5 text-sm font-semibold text-slate-600 hover:bg-slate-50">Cancel</button>
                <button type="submit" className="inline-flex items-center gap-2 rounded-lg bg-violet-700 px-4 py-2.5 text-sm font-semibold text-white hover:bg-violet-800">
                  <UserPlus className="h-4 w-4" />
                  Assign CR
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Permissions editor */}
      {modal === 'permissions' && selectedCR && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/50 p-3 sm:p-5">
          <div className="flex max-h-[94vh] w-full max-w-4xl flex-col overflow-hidden rounded-2xl bg-white shadow-2xl">
            <div className="flex items-start justify-between gap-3 border-b border-slate-100 p-5 sm:p-6">
              <div className="flex items-center gap-3">
                <div className="flex h-12 w-12 items-center justify-center rounded-xl bg-violet-100 text-violet-700">
                  <LockKeyhole className="h-6 w-6" />
                </div>
                <div>
                  <h2 className="text-xl font-bold text-slate-900">Permission editor</h2>
                  <p className="mt-1 text-sm text-slate-500">{selectedCR.name} · {selectedCR.semester} · Division {selectedCR.division}</p>
                  <p className="mt-1 text-xs text-violet-700">{Object.values(draftPermissions).filter(Boolean).length} of {permissionDefinitions.length} permissions enabled</p>
                </div>
              </div>
              <button type="button" onClick={() => setModal(null)} aria-label="Close permissions editor" className="rounded-lg p-2 text-slate-500 hover:bg-slate-100">
                <X className="h-5 w-5" />
              </button>
            </div>

            <div className="overflow-y-auto p-5 sm:p-6">
              <div className="mb-5 grid gap-2 sm:grid-cols-2 xl:grid-cols-3">
                {presetLabels.map((preset) => (
                  <button
                    key={preset.value}
                    type="button"
                    onClick={() => applyPreset(preset.value)}
                    className={`rounded-xl border p-3 text-left transition hover:shadow-sm ${preset.color}`}
                  >
                    <span className="block text-sm font-bold">{preset.label}</span>
                    <span className="mt-1 block text-[11px] leading-4 opacity-80">{preset.description}</span>
                  </button>
                ))}
              </div>

              <div className="mb-4 flex flex-wrap gap-2">
                {categories.map((category) => (
                  <button
                    key={category}
                    type="button"
                    onClick={() => setActiveCategory(category)}
                    className={`rounded-full px-3 py-2 text-xs font-semibold transition ${activeCategory === category ? 'bg-violet-700 text-white' : 'bg-slate-100 text-slate-600 hover:bg-slate-200'}`}
                  >
                    {category}
                  </button>
                ))}
              </div>

              <div className="space-y-3">
                {displayedPermissions.map((permission) => {
                  const Icon = permission.icon;
                  const enabled = draftPermissions[permission.key];

                  return (
                    <div key={permission.key} className={`flex flex-col justify-between gap-3 rounded-xl border p-4 transition sm:flex-row sm:items-center ${enabled ? 'border-emerald-200 bg-emerald-50/50' : 'border-slate-200 bg-white'}`}>
                      <div className="flex items-start gap-3">
                        <div className={`flex h-10 w-10 shrink-0 items-center justify-center rounded-xl ${permission.color}`}>
                          <Icon className="h-5 w-5" />
                        </div>
                        <div>
                          <p className="text-sm font-semibold text-slate-800">{permission.title}</p>
                          <p className="mt-1 max-w-xl text-xs leading-5 text-slate-500">{permission.description}</p>
                          <p className="mt-1 text-[10px] font-semibold uppercase tracking-wide text-slate-400">{permission.category}</p>
                        </div>
                      </div>

                      <button
                        type="button"
                        role="switch"
                        aria-checked={enabled}
                        onClick={() => setDraftPermissions((current) => ({
                          ...current,
                          [permission.key]: !current[permission.key],
                        }))}
                        className={`flex shrink-0 items-center gap-2 self-start rounded-full px-3 py-2 text-xs font-bold transition sm:self-center ${enabled ? 'bg-emerald-600 text-white' : 'bg-slate-200 text-slate-600'}`}
                      >
                        {enabled ? <Unlock className="h-3.5 w-3.5" /> : <LockKeyhole className="h-3.5 w-3.5" />}
                        {enabled ? 'Enabled' : 'Disabled'}
                        <span className={`relative ml-1 h-5 w-9 rounded-full ${enabled ? 'bg-emerald-800/40' : 'bg-slate-400/40'}`}>
                          <span className={`absolute top-0.5 h-4 w-4 rounded-full bg-white shadow transition-all ${enabled ? 'left-[18px]' : 'left-0.5'}`} />
                        </span>
                      </button>
                    </div>
                  );
                })}
              </div>

              <div className="mt-5 rounded-xl border border-amber-200 bg-amber-50 p-4">
                <div className="flex items-start gap-2">
                  <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0 text-amber-700" />
                  <p className="text-xs leading-5 text-amber-900">
                    <strong>Security note:</strong> “All Permissions” grants every permission listed here,
                    including publishing/deleting notices and editing attendance. It does not grant teacher
                    or administrator access. Actual access must be checked by your backend for every operation.
                  </p>
                </div>
              </div>
            </div>

            <div className="flex flex-wrap justify-between gap-2 border-t border-slate-100 bg-slate-50 px-5 py-4 sm:px-6">
              <button
                type="button"
                onClick={() => setDraftPermissions({ ...allOff })}
                className="inline-flex items-center gap-2 rounded-lg border border-rose-200 bg-white px-3 py-2.5 text-sm font-semibold text-rose-700 hover:bg-rose-50"
              >
                <Ban className="h-4 w-4" />
                Revoke All
              </button>
              <div className="flex gap-2">
                <button type="button" onClick={() => setModal(null)} className="rounded-lg border border-slate-200 bg-white px-4 py-2.5 text-sm font-semibold text-slate-600 hover:bg-slate-50">Cancel</button>
                <button type="button" onClick={savePermissions} className="inline-flex items-center gap-2 rounded-lg bg-violet-700 px-4 py-2.5 text-sm font-semibold text-white hover:bg-violet-800">
                  <Save className="h-4 w-4" />
                  Save Permissions
                </button>
              </div>
            </div>
          </div>
        </div>
      )}

      {/* Subject manager */}
      {modal === 'subjects' && selectedCR && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/40 p-4">
          <div className="w-full max-w-xl rounded-2xl bg-white p-6 shadow-2xl">
            <div className="flex items-start justify-between gap-3">
              <div>
                <p className="text-sm font-semibold text-violet-700">Class Assignment</p>
                <h2 className="mt-1 text-xl font-bold text-slate-900">Manage subjects</h2>
                <p className="mt-1 text-sm text-slate-500">{selectedCR.name}</p>
              </div>
              <button type="button" onClick={() => setModal(null)} aria-label="Close subject manager" className="rounded-lg p-2 text-slate-500 hover:bg-slate-100">
                <X className="h-5 w-5" />
              </button>
            </div>

            <div className="mt-5 flex gap-2">
              <select
                value={subjectToAdd}
                onChange={(event) => setSubjectToAdd(event.target.value)}
                className="h-11 min-w-0 flex-1 rounded-lg border border-slate-200 bg-white px-3 text-sm"
              >
                {subjectOptions.map((subject) => <option key={subject}>{subject}</option>)}
              </select>
              <button type="button" onClick={addSubject} className="inline-flex items-center gap-2 rounded-lg bg-violet-700 px-3 text-sm font-semibold text-white hover:bg-violet-800">
                <Plus className="h-4 w-4" />
                Add
              </button>
            </div>

            <div className="mt-4 space-y-2">
              {subjectDraft.map((subject) => (
                <div key={subject} className="flex items-center justify-between gap-3 rounded-lg border border-slate-200 p-3">
                  <span className="text-sm font-medium text-slate-700">{subject}</span>
                  <button
                    type="button"
                    onClick={() => setSubjectDraft((current) => current.filter((item) => item !== subject))}
                    title="Remove subject"
                    className="rounded-lg p-2 text-slate-500 hover:bg-rose-50 hover:text-rose-700"
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>
              ))}
              {subjectDraft.length === 0 && (
                <div className="rounded-xl bg-slate-50 p-6 text-center">
                  <BookOpen className="mx-auto h-7 w-7 text-slate-300" />
                  <p className="mt-2 text-sm text-slate-500">No subjects assigned yet.</p>
                </div>
              )}
            </div>

            <div className="mt-6 flex justify-end gap-2 border-t border-slate-100 pt-4">
              <button type="button" onClick={() => setModal(null)} className="rounded-lg border border-slate-200 px-4 py-2.5 text-sm font-semibold text-slate-600 hover:bg-slate-50">Cancel</button>
              <button type="button" onClick={saveSubjects} className="inline-flex items-center gap-2 rounded-lg bg-violet-700 px-4 py-2.5 text-sm font-semibold text-white hover:bg-violet-800">
                <Save className="h-4 w-4" />
                Save Subjects
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
