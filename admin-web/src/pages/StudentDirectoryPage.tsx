
import { useMemo, useRef, useState, type ChangeEvent, type FormEvent } from 'react';
import {
  Users,
  UserPlus,
  GraduationCap,
  UserCheck,
  Search,
  Plus,
  Download,
  Upload,
  Filter,
  X,
  Eye,
  Pencil,
  Trash2,
  Mail,
  Phone,
  CalendarDays,
  BookOpen,
  ShieldCheck,
  CheckCircle2,
  AlertCircle,
  ChevronDown,
  ArrowUpDown,
  MoreHorizontal,
  FileText,
  RefreshCw,
  Check,
  XCircle,
  UserRound,
  SlidersHorizontal,
  SearchX,
  Info,
} from 'lucide-react';

type StudentStatus = 'Active' | 'Inactive' | 'Graduated';

type Student = {
  id: string;
  name: string;
  enrollment: string;
  rollNumber: string;
  email: string;
  phone: string;
  semester: string;
  shift: string;
  division: string;
  status: StudentStatus;
  admissionYear: string;
  address: string;
};

const initialStudents: Student[] = [
  {
    id: 'STU-001',
    name: 'Aarav Sharma',
    enrollment: 'EN25IT001',
    rollNumber: 'IT501',
    email: 'aarav.sharma@example.com',
    phone: '9876501001',
    semester: 'Semester 5',
    shift: 'First Shift',
    division: 'A',
    status: 'Active',
    admissionYear: '2024',
    address: 'Mumbai, Maharashtra',
  },
  {
    id: 'STU-002',
    name: 'Ananya Patel',
    enrollment: 'EN25IT002',
    rollNumber: 'IT502',
    email: 'ananya.patel@example.com',
    phone: '9876501002',
    semester: 'Semester 5',
    shift: 'Second Shift',
    division: 'A',
    status: 'Active',
    admissionYear: '2024',
    address: 'Thane, Maharashtra',
  },
  {
    id: 'STU-003',
    name: 'Rohan Mehta',
    enrollment: 'EN25IT003',
    rollNumber: 'IT503',
    email: 'rohan.mehta@example.com',
    phone: '9876501003',
    semester: 'Semester 5',
    shift: 'First Shift',
    division: 'B',
    status: 'Inactive',
    admissionYear: '2024',
    address: 'Navi Mumbai, Maharashtra',
  },
  {
    id: 'STU-004',
    name: 'Priya Desai',
    enrollment: 'EN25IT004',
    rollNumber: 'IT504',
    email: 'priya.desai@example.com',
    phone: '9876501004',
    semester: 'Semester 4',
    shift: 'Second Shift',
    division: 'A',
    status: 'Active',
    admissionYear: '2024',
    address: 'Dombivli, Maharashtra',
  },
  {
    id: 'STU-005',
    name: 'Sara Khan',
    enrollment: 'EN25IT005',
    rollNumber: 'IT401',
    email: 'sara.khan@example.com',
    phone: '9876501005',
    semester: 'Semester 4',
    shift: 'First Shift',
    division: 'B',
    status: 'Graduated',
    admissionYear: '2023',
    address: 'Mumbai, Maharashtra',
  },
  {
    id: 'STU-006',
    name: 'Ishaan Verma',
    enrollment: 'EN25IT006',
    rollNumber: 'IT506',
    email: 'ishaan.verma@example.com',
    phone: '9876501006',
    semester: 'Semester 6',
    shift: 'First Shift',
    division: 'A',
    status: 'Active',
    admissionYear: '2023',
    address: 'Kalyan, Maharashtra',
  },
  {
    id: 'STU-007',
    name: 'Meera Joshi',
    enrollment: 'EN25IT007',
    rollNumber: 'IT507',
    email: 'meera.joshi@example.com',
    phone: '9876501007',
    semester: 'Semester 3',
    shift: 'Second Shift',
    division: 'A',
    status: 'Active',
    admissionYear: '2025',
    address: 'Thane, Maharashtra',
  },
  {
    id: 'STU-008',
    name: 'Kabir Shaikh',
    enrollment: 'EN25IT008',
    rollNumber: 'IT508',
    email: 'kabir.shaikh@example.com',
    phone: '9876501008',
    semester: 'Semester 2',
    shift: 'First Shift',
    division: 'B',
    status: 'Inactive',
    admissionYear: '2025',
    address: 'Mumbai, Maharashtra',
  },
];

const semesters = [
  'Semester 1',
  'Semester 2',
  'Semester 3',
  'Semester 4',
  'Semester 5',
  'Semester 6',
];

const emptyForm = {
  name: '',
  enrollment: '',
  rollNumber: '',
  email: '',
  phone: '',
  semester: 'Semester 1',
  shift: 'First Shift',
  division: 'A',
  status: 'Active' as StudentStatus,
  admissionYear: '2026',
  address: '',
};

const statusStyles: Record<StudentStatus, string> = {
  Active: 'bg-emerald-50 text-emerald-700 ring-emerald-200',
  Inactive: 'bg-amber-50 text-amber-700 ring-amber-200',
  Graduated: 'bg-violet-50 text-violet-700 ring-violet-200',
};

const avatarStyles = [
  'bg-blue-100 text-blue-700',
  'bg-violet-100 text-violet-700',
  'bg-emerald-100 text-emerald-700',
  'bg-amber-100 text-amber-700',
  'bg-rose-100 text-rose-700',
  'bg-cyan-100 text-cyan-700',
];

function downloadCSV(filename: string, rows: string[][]) {
  const content = rows
    .map((row) =>
      row
        .map((value) => `"${String(value).replace(/"/g, '""')}"`)
        .join(',')
    )
    .join('\r\n');

  const blob = new Blob(['\uFEFF' + content], {
    type: 'text/csv;charset=utf-8;',
  });

  const url = URL.createObjectURL(blob);
  const anchor = document.createElement('a');
  anchor.href = url;
  anchor.download = filename;
  anchor.click();
  URL.revokeObjectURL(url);
}

function parseCSVLine(line: string): string[] {
  const result: string[] = [];
  let current = '';
  let quoted = false;

  for (let i = 0; i < line.length; i++) {
    const char = line[i];

    if (char === '"' && line[i + 1] === '"' && quoted) {
      current += '"';
      i++;
    } else if (char === '"') {
      quoted = !quoted;
    } else if (char === ',' && !quoted) {
      result.push(current.trim());
      current = '';
    } else {
      current += char;
    }
  }

  result.push(current.trim());
  return result;
}

function initials(name: string) {
  return name
    .trim()
    .split(/\s+/)
    .map((part) => part[0])
    .join('')
    .slice(0, 2)
    .toUpperCase();
}

export function StudentDirectoryPage() {
  const [students, setStudents] = useState<Student[]>(initialStudents);
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('All Statuses');
  const [semesterFilter, setSemesterFilter] = useState('All Semesters');
  const [shiftFilter, setShiftFilter] = useState('All Shifts');
  const [divisionFilter, setDivisionFilter] = useState('All Divisions');
  const [sortBy, setSortBy] = useState('name');
  const [sortDirection, setSortDirection] = useState<'asc' | 'desc'>('asc');
  const [showFilters, setShowFilters] = useState(false);
  const [selectedIds, setSelectedIds] = useState<string[]>([]);
  const [modal, setModal] = useState<'add' | 'edit' | 'view' | 'bulk' | null>(null);
  const [selectedStudent, setSelectedStudent] = useState<Student | null>(null);
  const [form, setForm] = useState({ ...emptyForm });
  const [bulkStatus, setBulkStatus] = useState<StudentStatus>('Active');
  const [message, setMessage] = useState('');
  const [messageType, setMessageType] = useState<'success' | 'error' | 'info'>('info');
  const [fileName, setFileName] = useState('');
  const fileInputRef = useRef<HTMLInputElement>(null);

  const activeCount = students.filter((student) => student.status === 'Active').length;
  const inactiveCount = students.filter((student) => student.status === 'Inactive').length;
  const graduatedCount = students.filter((student) => student.status === 'Graduated').length;

  const filteredStudents = useMemo(() => {
    const query = search.trim().toLowerCase();

    const result = students.filter((student) => {
      const searchable = [
        student.name,
        student.enrollment,
        student.rollNumber,
        student.email,
        student.phone,
        student.address,
      ].join(' ').toLowerCase();

      return (
        searchable.includes(query) &&
        (statusFilter === 'All Statuses' || student.status === statusFilter) &&
        (semesterFilter === 'All Semesters' || student.semester === semesterFilter) &&
        (shiftFilter === 'All Shifts' || student.shift === shiftFilter) &&
        (divisionFilter === 'All Divisions' || student.division === divisionFilter)
      );
    });

    result.sort((a, b) => {
      const left = String(a[sortBy as keyof Student] ?? '').toLowerCase();
      const right = String(b[sortBy as keyof Student] ?? '').toLowerCase();
      const comparison = left.localeCompare(right, undefined, { numeric: true });
      return sortDirection === 'asc' ? comparison : -comparison;
    });

    return result;
  }, [
    students,
    search,
    statusFilter,
    semesterFilter,
    shiftFilter,
    divisionFilter,
    sortBy,
    sortDirection,
  ]);

  const semesterStats = useMemo(
    () =>
      semesters.map((semester) => ({
        semester,
        count: students.filter(
          (student) => student.semester === semester && student.status !== 'Graduated'
        ).length,
      })),
    [students]
  );

  const maxSemesterCount = Math.max(1, ...semesterStats.map((item) => item.count));

  function notify(
    text: string,
    type: 'success' | 'error' | 'info' = 'info'
  ) {
    setMessage(text);
    setMessageType(type);
  }

  function openAdd() {
    setSelectedStudent(null);
    setForm({ ...emptyForm });
    setModal('add');
  }

  function openEdit(student: Student) {
    setSelectedStudent(student);
    setForm({
      name: student.name,
      enrollment: student.enrollment,
      rollNumber: student.rollNumber,
      email: student.email,
      phone: student.phone,
      semester: student.semester,
      shift: student.shift,
      division: student.division,
      status: student.status,
      admissionYear: student.admissionYear,
      address: student.address,
    });
    setModal('edit');
  }

  function saveStudent(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();

    const duplicate = students.some(
      (student) =>
        student.id !== selectedStudent?.id &&
        (
          student.enrollment.toLowerCase() === form.enrollment.trim().toLowerCase() ||
          student.rollNumber.toLowerCase() === form.rollNumber.trim().toLowerCase() ||
          student.email.toLowerCase() === form.email.trim().toLowerCase()
        )
    );

    if (duplicate) {
      notify('Enrollment number, roll number or email already exists.', 'error');
      return;
    }

    const studentData = {
      ...form,
      name: form.name.trim(),
      enrollment: form.enrollment.trim(),
      rollNumber: form.rollNumber.trim(),
      email: form.email.trim(),
      phone: form.phone.trim(),
      address: form.address.trim(),
    };

    if (modal === 'edit' && selectedStudent) {
      setStudents((current) =>
        current.map((student) =>
          student.id === selectedStudent.id
            ? { ...student, ...studentData }
            : student
        )
      );
      notify('Student details updated in the local preview.', 'success');
    } else {
      const newStudent: Student = {
        ...studentData,
        id: `STU-${Date.now().toString().slice(-7)}`,
      };
      setStudents((current) => [newStudent, ...current]);
      notify('Student added to the local preview.', 'success');
    }

    setModal(null);
  }

  function deleteStudent(student: Student) {
    if (!window.confirm(`Remove ${student.name} from this local preview?`)) return;

    setStudents((current) => current.filter((item) => item.id !== student.id));
    setSelectedIds((current) => current.filter((id) => id !== student.id));
    if (selectedStudent?.id === student.id) setSelectedStudent(null);
    notify('Student removed from the local preview.', 'success');
  }

  function toggleSelection(id: string) {
    setSelectedIds((current) =>
      current.includes(id)
        ? current.filter((item) => item !== id)
        : [...current, id]
    );
  }

  function toggleAllVisible() {
    const visibleIds = filteredStudents.map((student) => student.id);
    const allSelected = visibleIds.length > 0 &&
      visibleIds.every((id) => selectedIds.includes(id));

    setSelectedIds((current) =>
      allSelected
        ? current.filter((id) => !visibleIds.includes(id))
        : [...new Set([...current, ...visibleIds])]
    );
  }

  function applyBulkStatus() {
    if (selectedIds.length === 0) {
      notify('Select at least one student first.', 'error');
      return;
    }

    setStudents((current) =>
      current.map((student) =>
        selectedIds.includes(student.id)
          ? { ...student, status: bulkStatus }
          : student
      )
    );

    notify(
      `${selectedIds.length} selected preview record(s) marked ${bulkStatus}.`,
      'success'
    );
    setSelectedIds([]);
    setModal(null);
  }

  function exportStudents(list: Student[]) {
    const headers = [
      'Name',
      'Enrollment Number',
      'Roll Number',
      'Email',
      'Phone',
      'Semester',
      'Shift',
      'Division',
      'Status',
      'Admission Year',
      'Address',
    ];

    const rows = list.map((student) => [
      student.name,
      student.enrollment,
      student.rollNumber,
      student.email,
      student.phone,
      student.semester,
      student.shift,
      student.division,
      student.status,
      student.admissionYear,
      student.address,
    ]);

    downloadCSV('mygpm-student-directory-preview.csv', [headers, ...rows]);
    notify(`${list.length} student record(s) exported to CSV.`, 'success');
  }

  function downloadTemplate() {
    downloadCSV('mygpm-student-template.csv', [[
      'Name',
      'Enrollment Number',
      'Roll Number',
      'Email',
      'Phone',
      'Semester',
      'Shift',
      'Division',
      'Status',
      'Admission Year',
      'Address',
    ], [
      'Example Student',
      'EN26IT001',
      'IT601',
      'student@example.com',
      '9876500000',
      'Semester 1',
      'First Shift',
      'A',
      'Active',
      '2026',
      'Mumbai, Maharashtra',
    ]]);
    notify('CSV template downloaded.', 'success');
  }

  async function importCSV(file?: File) {
    if (!file) return;

    if (!/\.csv$/i.test(file.name)) {
      notify('Please select a CSV file.', 'error');
      return;
    }

    try {
      const text = await file.text();
      const lines = text.split(/\r?\n/).filter((line) => line.trim());

      if (lines.length < 2) {
        notify('The CSV contains no student rows.', 'error');
        return;
      }

      const headers = parseCSVLine(lines[0]).map((header) =>
        header.trim().toLowerCase().replace(/[^a-z0-9]/g, '')
      );

      const aliases: Record<string, string[]> = {
        name: ['name', 'fullname', 'studentname'],
        enrollment: ['enrollment', 'enrollmentnumber', 'enrollmentno', 'enrolmentnumber'],
        rollNumber: ['rollnumber', 'rollno', 'roll'],
        email: ['email', 'emailaddress'],
        phone: ['phone', 'phonenumber', 'mobile'],
        semester: ['semester', 'term'],
        shift: ['shift'],
        division: ['division', 'div'],
        status: ['status'],
        admissionYear: ['admissionyear', 'yearofadmission'],
        address: ['address', 'city'],
      };

      const indexes: Record<string, number> = {};
      for (const [field, options] of Object.entries(aliases)) {
        indexes[field] = headers.findIndex((header) => options.includes(header));
      }

      const missing = ['name', 'enrollment', 'rollNumber', 'email', 'semester']
        .filter((field) => indexes[field] === -1);

      if (missing.length) {
        notify(`Missing required columns: ${missing.join(', ')}. Download the template.`, 'error');
        return;
      }

      const knownEnrollments = new Set(students.map((student) => student.enrollment.toLowerCase()));
      const knownRolls = new Set(students.map((student) => student.rollNumber.toLowerCase()));
      const knownEmails = new Set(students.map((student) => student.email.toLowerCase()));
      const imported: Student[] = [];
      let skipped = 0;

      for (const line of lines.slice(1)) {
        const cells = parseCSVLine(line);
        const get = (field: string) =>
          indexes[field] >= 0 ? cells[indexes[field]]?.trim() ?? '' : '';

        const name = get('name');
        const enrollment = get('enrollment');
        const rollNumber = get('rollNumber');
        const email = get('email');
        const semesterText = get('semester');

        if (!name || !enrollment || !rollNumber || !email || !semesterText) {
          skipped++;
          continue;
        }

        if (
          knownEnrollments.has(enrollment.toLowerCase()) ||
          knownRolls.has(rollNumber.toLowerCase()) ||
          knownEmails.has(email.toLowerCase()) ||
          !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)
        ) {
          skipped++;
          continue;
        }

        const semesterMatch = semesterText.match(/\d+/);
        if (!semesterMatch || Number(semesterMatch[0]) < 1 || Number(semesterMatch[0]) > 6) {
          skipped++;
          continue;
        }

        const statusText = get('status').toLowerCase();
        const status: StudentStatus =
          statusText === 'inactive'
            ? 'Inactive'
            : statusText === 'graduated'
              ? 'Graduated'
              : 'Active';

        const student: Student = {
          id: `STU-${Date.now()}-${imported.length}`,
          name,
          enrollment,
          rollNumber,
          email,
          phone: get('phone'),
          semester: `Semester ${semesterMatch[0]}`,
          shift: /second/i.test(get('shift')) ? 'Second Shift' : 'First Shift',
          division: get('division') || 'A',
          status,
          admissionYear: get('admissionYear') || '2026',
          address: get('address'),
        };

        imported.push(student);
        knownEnrollments.add(enrollment.toLowerCase());
        knownRolls.add(rollNumber.toLowerCase());
        knownEmails.add(email.toLowerCase());
      }

      if (!imported.length) {
        notify('No valid new students found. Check the CSV and duplicate records.', 'error');
        return;
      }

      setStudents((current) => [...imported, ...current]);
      setFileName(file.name);
      setSelectedIds([]);
      notify(
        `${imported.length} record(s) imported into the local preview${skipped ? `; ${skipped} row(s) skipped` : ''}.`,
        'success'
      );
    } catch {
      notify('Could not read the CSV file. Please try the template.', 'error');
    }
  }

  function clearFilters() {
    setSearch('');
    setStatusFilter('All Statuses');
    setSemesterFilter('All Semesters');
    setShiftFilter('All Shifts');
    setDivisionFilter('All Divisions');
  }

  function resetDemo() {
    if (!window.confirm('Reset all local changes and restore the original sample students?')) return;

    setStudents(initialStudents);
    setSelectedIds([]);
    setFileName('');
    clearFilters();
    notify('Student preview reset to the original sample records.', 'success');
  }

  const cards = [
    {
      title: 'Total Students',
      value: students.length,
      subtitle: 'All preview records',
      icon: Users,
      bg: 'from-blue-50 to-white',
      border: 'border-blue-100',
      iconStyle: 'bg-blue-100 text-blue-700',
      bar: 'bg-blue-500',
      percentage: 100,
    },
    {
      title: 'Active Students',
      value: activeCount,
      subtitle: 'Marked active',
      icon: UserCheck,
      bg: 'from-emerald-50 to-white',
      border: 'border-emerald-100',
      iconStyle: 'bg-emerald-100 text-emerald-700',
      bar: 'bg-emerald-500',
      percentage: students.length ? (activeCount / students.length) * 100 : 0,
    },
    {
      title: 'Inactive Students',
      value: inactiveCount,
      subtitle: 'Require review',
      icon: AlertCircle,
      bg: 'from-amber-50 to-white',
      border: 'border-amber-100',
      iconStyle: 'bg-amber-100 text-amber-700',
      bar: 'bg-amber-500',
      percentage: students.length ? (inactiveCount / students.length) * 100 : 0,
    },
    {
      title: 'Graduated',
      value: graduatedCount,
      subtitle: 'Historical records',
      icon: GraduationCap,
      bg: 'from-violet-50 to-white',
      border: 'border-violet-100',
      iconStyle: 'bg-violet-100 text-violet-700',
      bar: 'bg-violet-500',
      percentage: students.length ? (graduatedCount / students.length) * 100 : 0,
    },
  ];

  return (
    <div className="min-h-screen bg-[#f5f7fc] px-4 py-6 sm:px-6 lg:px-8">
      <div className="mx-auto max-w-[1500px] space-y-6">

        {/* Page header */}
        <header className="flex flex-col justify-between gap-4 lg:flex-row lg:items-end">
          <div>
            <p className="text-sm font-semibold text-blue-700">Student Management</p>
            <h1 className="mt-1 text-3xl font-bold tracking-tight text-slate-900">
              Student Directory
            </h1>
            <p className="mt-2 max-w-2xl text-sm leading-6 text-slate-500">
              Search, organise, inspect and manage student profile records from one workspace.
            </p>
          </div>

          <div className="flex flex-wrap gap-2">
            <button
              type="button"
              onClick={downloadTemplate}
              className="inline-flex items-center gap-2 rounded-lg border border-slate-200 bg-white px-4 py-2.5 text-sm font-semibold text-slate-700 hover:bg-slate-50"
            >
              <Download className="h-4 w-4" />
              CSV Template
            </button>
            <button
              type="button"
              onClick={() => fileInputRef.current?.click()}
              className="inline-flex items-center gap-2 rounded-lg border border-slate-200 bg-white px-4 py-2.5 text-sm font-semibold text-slate-700 hover:bg-slate-50"
            >
              <Upload className="h-4 w-4" />
              Import CSV
            </button>
            <button
              type="button"
              onClick={openAdd}
              className="inline-flex items-center gap-2 rounded-lg bg-blue-700 px-4 py-2.5 text-sm font-semibold text-white shadow-sm hover:bg-blue-800"
            >
              <Plus className="h-4 w-4" />
              Add Student
            </button>
          </div>
        </header>

        <input
          ref={fileInputRef}
          type="file"
          accept=".csv,text/csv"
          className="hidden"
          onChange={(event: ChangeEvent<HTMLInputElement>) => {
            void importCSV(event.target.files?.[0]);
            event.target.value = '';
          }}
        />

        <div className="flex items-start gap-3 rounded-xl border border-blue-200 bg-blue-50 px-4 py-3.5 text-sm text-blue-900">
          <Info className="mt-0.5 h-5 w-5 shrink-0 text-blue-700" />
          <div>
            <p className="font-semibold">Student directory preview</p>
            <p className="mt-0.5 leading-5 text-blue-800">
              These are illustrative records. Add, edit, delete, bulk status updates and CSV imports
              affect this page's local state only, not your Supabase database.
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
          {cards.map((card) => {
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
                  <div
                    className={`h-full rounded-full ${card.bar}`}
                    style={{ width: `${card.percentage}%` }}
                  />
                </div>
              </article>
            );
          })}
        </section>

        {/* Semester distribution and directory health */}
        <section className="grid gap-5 xl:grid-cols-5">
          <article className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6 xl:col-span-3">
            <div className="flex items-center gap-3">
              <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-cyan-100 text-cyan-700">
                <BookOpen className="h-5 w-5" />
              </div>
              <div>
                <h2 className="font-bold text-slate-900">Semester distribution</h2>
                <p className="mt-1 text-xs text-slate-500">
                  Active and inactive students across semesters
                </p>
              </div>
            </div>

            <div className="mt-6 space-y-4">
              {semesterStats.map((item, index) => (
                <button
                  key={item.semester}
                  type="button"
                  onClick={() => {
                    setSemesterFilter(item.semester);
                    setSearch('');
                  }}
                  className="group w-full text-left"
                >
                  <div className="mb-1.5 flex items-center justify-between gap-3">
                    <span className="text-xs font-medium text-slate-600 group-hover:text-blue-700">
                      {item.semester}
                    </span>
                    <span className="text-xs font-bold text-slate-800">{item.count}</span>
                  </div>
                  <div className="h-3 overflow-hidden rounded-full bg-slate-100">
                    <div
                      className={`h-full rounded-full transition-all duration-500 ${avatarStyles[index].split(' ')[0].replace('bg-', 'bg-')}`}
                      style={{
                        width: `${(item.count / maxSemesterCount) * 100}%`,
                        backgroundColor: [
                          '#3b82f6',
                          '#8b5cf6',
                          '#06b6d4',
                          '#f59e0b',
                          '#10b981',
                          '#f43f5e',
                        ][index],
                      }}
                    />
                  </div>
                </button>
              ))}
            </div>
            <p className="mt-5 text-xs text-slate-400">
              Tip: click a semester bar to filter the directory below.
            </p>
          </article>

          <article className="overflow-hidden rounded-2xl bg-gradient-to-br from-[#1748a4] via-[#355fd1] to-[#7555d8] p-6 text-white shadow-lg shadow-blue-200/50 xl:col-span-2">
            <div className="flex items-center gap-3">
              <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-white/15">
                <ShieldCheck className="h-5 w-5" />
              </div>
              <div>
                <h2 className="font-bold">Directory overview</h2>
                <p className="mt-1 text-xs text-blue-100">Student status breakdown</p>
              </div>
            </div>

            <div className="mt-7 flex items-center gap-5">
              <div
                className="relative h-32 w-32 shrink-0 rounded-full"
                style={{
                  background: `conic-gradient(#34d399 0% ${students.length ? activeCount / students.length * 100 : 0}%, #fbbf24 ${students.length ? activeCount / students.length * 100 : 0}% ${students.length ? (activeCount + inactiveCount) / students.length * 100 : 0}%, #c4b5fd ${students.length ? (activeCount + inactiveCount) / students.length * 100 : 0}% 100%)`,
                }}
              >
                <div className="absolute inset-4 flex flex-col items-center justify-center rounded-full bg-[#2c55bd]">
                  <span className="text-2xl font-bold">{students.length}</span>
                  <span className="text-[10px] text-blue-100">Students</span>
                </div>
              </div>

              <div className="min-w-0 flex-1 space-y-4">
                {[
                  { label: 'Active', count: activeCount, dot: 'bg-emerald-300' },
                  { label: 'Inactive', count: inactiveCount, dot: 'bg-amber-300' },
                  { label: 'Graduated', count: graduatedCount, dot: 'bg-violet-300' },
                ].map((item) => (
                  <div key={item.label} className="flex items-center justify-between gap-2">
                    <span className="flex items-center gap-2 text-sm text-blue-50">
                      <span className={`h-2.5 w-2.5 rounded-full ${item.dot}`} />
                      {item.label}
                    </span>
                    <span className="font-bold">{item.count}</span>
                  </div>
                ))}
              </div>
            </div>

            <button
              type="button"
              onClick={() => {
                setStatusFilter('Active');
                setSearch('');
              }}
              className="mt-7 flex w-full items-center justify-between rounded-xl border border-white/20 bg-white/10 px-4 py-3 text-sm font-semibold transition hover:bg-white/20"
            >
              View active students
              <ArrowUpDown className="h-4 w-4" />
            </button>
            <p className="mt-3 text-xs leading-5 text-blue-100">
              Counts update as you add, edit or remove preview records.
            </p>
          </article>
        </section>

        {/* Main student table */}
        <section className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm">
          <div className="border-b border-slate-100 p-5 sm:p-6">
            <div className="flex flex-col justify-between gap-4 lg:flex-row lg:items-center">
              <div>
                <h2 className="text-lg font-bold text-slate-900">All students</h2>
                <p className="mt-1 text-sm text-slate-500">
                  Manage profiles, update statuses and export records.
                </p>
              </div>

              <div className="flex flex-wrap gap-2">
                <button
                  type="button"
                  onClick={() => setShowFilters((current) => !current)}
                  className={`inline-flex items-center gap-2 rounded-lg border px-3 py-2.5 text-sm font-medium ${
                    showFilters
                      ? 'border-blue-300 bg-blue-50 text-blue-700'
                      : 'border-slate-200 bg-white text-slate-600 hover:bg-slate-50'
                  }`}
                >
                  <SlidersHorizontal className="h-4 w-4" />
                  Filters
                  <ChevronDown className={`h-4 w-4 transition ${showFilters ? 'rotate-180' : ''}`} />
                </button>
                <button
                  type="button"
                  onClick={() => exportStudents(filteredStudents)}
                  className="inline-flex items-center gap-2 rounded-lg border border-slate-200 bg-white px-3 py-2.5 text-sm font-medium text-slate-600 hover:bg-slate-50"
                >
                  <Download className="h-4 w-4" />
                  Export
                </button>
                <button
                  type="button"
                  onClick={resetDemo}
                  className="inline-flex items-center gap-2 rounded-lg border border-slate-200 bg-white px-3 py-2.5 text-sm font-medium text-slate-600 hover:bg-slate-50"
                >
                  <RefreshCw className="h-4 w-4" />
                  Reset
                </button>
              </div>
            </div>

            <div className="mt-5 flex flex-col gap-3 lg:flex-row lg:items-center">
              <div className="relative min-w-0 flex-1">
                <Search className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
                <input
                  value={search}
                  onChange={(event) => setSearch(event.target.value)}
                  placeholder="Search name, enrollment, roll number, email or phone..."
                  className="h-11 w-full rounded-lg border border-slate-200 pl-10 pr-3 text-sm outline-none focus:border-blue-400"
                />
              </div>
              <span className="text-xs text-slate-500">
                Showing {filteredStudents.length} of {students.length}
              </span>
            </div>

            {showFilters && (
              <div className="mt-4 grid gap-3 rounded-xl bg-slate-50 p-4 sm:grid-cols-2 xl:grid-cols-4">
                <label className="text-xs font-semibold text-slate-600">
                  Status
                  <select
                    value={statusFilter}
                    onChange={(event) => setStatusFilter(event.target.value)}
                    className="mt-2 h-10 w-full rounded-lg border border-slate-200 bg-white px-3 text-sm font-normal"
                  >
                    <option>All Statuses</option>
                    <option>Active</option>
                    <option>Inactive</option>
                    <option>Graduated</option>
                  </select>
                </label>
                <label className="text-xs font-semibold text-slate-600">
                  Semester
                  <select
                    value={semesterFilter}
                    onChange={(event) => setSemesterFilter(event.target.value)}
                    className="mt-2 h-10 w-full rounded-lg border border-slate-200 bg-white px-3 text-sm font-normal"
                  >
                    <option>All Semesters</option>
                    {semesters.map((semester) => <option key={semester}>{semester}</option>)}
                  </select>
                </label>
                <label className="text-xs font-semibold text-slate-600">
                  Shift
                  <select
                    value={shiftFilter}
                    onChange={(event) => setShiftFilter(event.target.value)}
                    className="mt-2 h-10 w-full rounded-lg border border-slate-200 bg-white px-3 text-sm font-normal"
                  >
                    <option>All Shifts</option>
                    <option>First Shift</option>
                    <option>Second Shift</option>
                  </select>
                </label>
                <label className="text-xs font-semibold text-slate-600">
                  Division
                  <select
                    value={divisionFilter}
                    onChange={(event) => setDivisionFilter(event.target.value)}
                    className="mt-2 h-10 w-full rounded-lg border border-slate-200 bg-white px-3 text-sm font-normal"
                  >
                    <option>All Divisions</option>
                    <option>A</option>
                    <option>B</option>
                    <option>C</option>
                  </select>
                </label>
                <button
                  type="button"
                  onClick={clearFilters}
                  className="text-left text-xs font-semibold text-blue-700 hover:underline sm:col-span-2 xl:col-span-4"
                >
                  Clear all filters
                </button>
              </div>
            )}

            {selectedIds.length > 0 && (
              <div className="mt-4 flex flex-col justify-between gap-3 rounded-xl border border-blue-200 bg-blue-50 p-3 sm:flex-row sm:items-center">
                <p className="text-sm font-semibold text-blue-900">
                  {selectedIds.length} student(s) selected
                </p>
                <div className="flex flex-wrap gap-2">
                  <button
                    type="button"
                    onClick={() => setModal('bulk')}
                    className="rounded-lg bg-blue-700 px-3 py-2 text-xs font-semibold text-white hover:bg-blue-800"
                  >
                    Change Status
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      const selected = students.filter((student) => selectedIds.includes(student.id));
                      exportStudents(selected);
                    }}
                    className="rounded-lg border border-blue-200 bg-white px-3 py-2 text-xs font-semibold text-blue-700 hover:bg-blue-100"
                  >
                    Export Selected
                  </button>
                  <button
                    type="button"
                    onClick={() => setSelectedIds([])}
                    className="rounded-lg border border-blue-200 bg-white px-3 py-2 text-xs font-semibold text-blue-700 hover:bg-blue-100"
                  >
                    Clear Selection
                  </button>
                </div>
              </div>
            )}
          </div>

          <div className="overflow-x-auto">
            <table className="w-full min-w-[1100px] text-left text-sm">
              <thead className="bg-slate-50 text-xs uppercase tracking-wide text-slate-500">
                <tr>
                  <th className="w-12 px-5 py-4">
                    <input
                      type="checkbox"
                      aria-label="Select all visible students"
                      checked={filteredStudents.length > 0 && filteredStudents.every((student) => selectedIds.includes(student.id))}
                      onChange={toggleAllVisible}
                      className="h-4 w-4 rounded border-slate-300 accent-blue-600"
                    />
                  </th>
                  <th className="px-4 py-4 font-semibold">
                    <button
                      type="button"
                      onClick={() => {
                        setSortBy('name');
                        setSortDirection((current) => current === 'asc' ? 'desc' : 'asc');
                      }}
                      className="inline-flex items-center gap-1.5 hover:text-blue-700"
                    >
                      Student <ArrowUpDown className="h-3.5 w-3.5" />
                    </button>
                  </th>
                  <th className="px-4 py-4 font-semibold">Enrollment</th>
                  <th className="px-4 py-4 font-semibold">Semester</th>
                  <th className="px-4 py-4 font-semibold">Shift / Div.</th>
                  <th className="px-4 py-4 font-semibold">Status</th>
                  <th className="px-5 py-4 text-right font-semibold">Actions</th>
                </tr>
              </thead>

              <tbody className="divide-y divide-slate-100">
                {filteredStudents.map((student, index) => (
                  <tr
                    key={student.id}
                    className={`transition hover:bg-blue-50/40 ${selectedIds.includes(student.id) ? 'bg-blue-50/60' : ''}`}
                  >
                    <td className="px-5 py-4">
                      <input
                        type="checkbox"
                        aria-label={`Select ${student.name}`}
                        checked={selectedIds.includes(student.id)}
                        onChange={() => toggleSelection(student.id)}
                        className="h-4 w-4 rounded border-slate-300 accent-blue-600"
                      />
                    </td>

                    <td className="px-4 py-4">
                      <button
                        type="button"
                        onClick={() => {
                          setSelectedStudent(student);
                          setModal('view');
                        }}
                        className="flex items-center gap-3 text-left"
                      >
                        <div className={`flex h-10 w-10 shrink-0 items-center justify-center rounded-xl text-sm font-bold ${avatarStyles[index % avatarStyles.length]}`}>
                          {initials(student.name)}
                        </div>
                        <div>
                          <p className="font-semibold text-slate-800 hover:text-blue-700">{student.name}</p>
                          <p className="mt-1 text-xs text-slate-500">{student.rollNumber}</p>
                        </div>
                      </button>
                    </td>

                    <td className="px-4 py-4">
                      <p className="font-medium text-slate-700">{student.enrollment}</p>
                      <p className="mt-1 text-xs text-slate-400">{student.email}</p>
                    </td>

                    <td className="px-4 py-4 text-slate-600">{student.semester}</td>
                    <td className="px-4 py-4 text-slate-600">
                      <p>{student.shift}</p>
                      <p className="mt-1 text-xs text-slate-400">Division {student.division}</p>
                    </td>

                    <td className="px-4 py-4">
                      <span className={`rounded-full px-2.5 py-1.5 text-xs font-semibold ring-1 ring-inset ${statusStyles[student.status]}`}>
                        {student.status}
                      </span>
                    </td>

                    <td className="px-5 py-4">
                      <div className="flex justify-end gap-1">
                        <button
                          type="button"
                          title="View profile"
                          onClick={() => {
                            setSelectedStudent(student);
                            setModal('view');
                          }}
                          className="rounded-lg p-2 text-slate-500 hover:bg-blue-50 hover:text-blue-700"
                        >
                          <Eye className="h-4 w-4" />
                        </button>
                        <button
                          type="button"
                          title="Edit student"
                          onClick={() => openEdit(student)}
                          className="rounded-lg p-2 text-slate-500 hover:bg-violet-50 hover:text-violet-700"
                        >
                          <Pencil className="h-4 w-4" />
                        </button>
                        <button
                          type="button"
                          title="Delete from preview"
                          onClick={() => deleteStudent(student)}
                          className="rounded-lg p-2 text-slate-500 hover:bg-rose-50 hover:text-rose-700"
                        >
                          <Trash2 className="h-4 w-4" />
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}

                {filteredStudents.length === 0 && (
                  <tr>
                    <td colSpan={7} className="px-5 py-14 text-center">
                      <SearchX className="mx-auto h-9 w-9 text-slate-300" />
                      <p className="mt-3 font-semibold text-slate-700">No students found</p>
                      <p className="mt-1 text-sm text-slate-500">Try a different search or clear the filters.</p>
                      <button
                        type="button"
                        onClick={clearFilters}
                        className="mt-3 text-sm font-semibold text-blue-700 hover:underline"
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
            <span>Local preview · No database records changed</span>
            <span>{filteredStudents.length} matching student(s)</span>
          </div>
        </section>

        {/* Helpful operation cards */}
        <section className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
          {[
            {
              title: 'Student Profiles',
              description: 'View contact, enrolment, semester and status details.',
              icon: UserRound,
              color: 'bg-blue-100 text-blue-700',
            },
            {
              title: 'Bulk Operations',
              description: 'Select multiple students and change their preview status.',
              icon: Users,
              color: 'bg-violet-100 text-violet-700',
            },
            {
              title: 'CSV Management',
              description: 'Import new preview records and export filtered results.',
              icon: FileText,
              color: 'bg-emerald-100 text-emerald-700',
            },
            {
              title: 'Academic Records',
              description: 'Filter by semester, shift, division and admission status.',
              icon: CalendarDays,
              color: 'bg-amber-100 text-amber-700',
            },
          ].map((item) => {
            const Icon = item.icon;

            return (
              <article key={item.title} className="flex gap-3 rounded-xl border border-slate-200 bg-white p-4">
                <div className={`flex h-10 w-10 shrink-0 items-center justify-center rounded-xl ${item.color}`}>
                  <Icon className="h-5 w-5" />
                </div>
                <div>
                  <h3 className="text-sm font-semibold text-slate-800">{item.title}</h3>
                  <p className="mt-1 text-xs leading-5 text-slate-500">{item.description}</p>
                </div>
              </article>
            );
          })}
        </section>

        <footer className="flex flex-col justify-between gap-2 border-t border-slate-200 py-4 text-xs text-slate-400 sm:flex-row">
          <span>MyGPM · Government Polytechnic Mumbai</span>
          <span>Student Directory · UI Preview</span>
        </footer>
      </div>

      {/* Add / edit form */}
      {(modal === 'add' || modal === 'edit') && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/40 p-4">
          <div className="max-h-[92vh] w-full max-w-2xl overflow-y-auto rounded-2xl bg-white p-6 shadow-2xl">
            <div className="flex items-start justify-between gap-3">
              <div>
                <p className="text-sm font-semibold text-blue-700">Student Management</p>
                <h2 className="mt-1 text-xl font-bold text-slate-900">
                  {modal === 'edit' ? 'Edit Student Profile' : 'Add New Student'}
                </h2>
                <p className="mt-1 text-sm text-slate-500">
                  Enter the student's academic and contact details.
                </p>
              </div>
              <button
                type="button"
                onClick={() => setModal(null)}
                aria-label="Close form"
                className="rounded-lg p-2 text-slate-500 hover:bg-slate-100"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <form onSubmit={saveStudent} className="mt-6 space-y-5">
              <div className="grid gap-4 sm:grid-cols-2">
                <label className="text-sm font-medium text-slate-700">
                  Full name *
                  <input
                    required
                    minLength={2}
                    value={form.name}
                    onChange={(event) => setForm({ ...form, name: event.target.value })}
                    placeholder="Student full name"
                    className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 px-3 text-sm outline-none focus:border-blue-400"
                  />
                </label>

                <label className="text-sm font-medium text-slate-700">
                  Enrollment number *
                  <input
                    required
                    value={form.enrollment}
                    onChange={(event) => setForm({ ...form, enrollment: event.target.value })}
                    placeholder="EN26IT001"
                    className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 px-3 text-sm outline-none focus:border-blue-400"
                  />
                </label>

                <label className="text-sm font-medium text-slate-700">
                  Roll number *
                  <input
                    required
                    value={form.rollNumber}
                    onChange={(event) => setForm({ ...form, rollNumber: event.target.value })}
                    placeholder="IT601"
                    className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 px-3 text-sm outline-none focus:border-blue-400"
                  />
                </label>

                <label className="text-sm font-medium text-slate-700">
                  Email address *
                  <input
                    required
                    type="email"
                    value={form.email}
                    onChange={(event) => setForm({ ...form, email: event.target.value })}
                    placeholder="student@example.com"
                    className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 px-3 text-sm outline-none focus:border-blue-400"
                  />
                </label>

                <label className="text-sm font-medium text-slate-700">
                  Phone number
                  <input
                    type="tel"
                    value={form.phone}
                    onChange={(event) => setForm({ ...form, phone: event.target.value })}
                    placeholder="Contact number"
                    className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 px-3 text-sm outline-none focus:border-blue-400"
                  />
                </label>

                <label className="text-sm font-medium text-slate-700">
                  Admission year
                  <input
                    value={form.admissionYear}
                    onChange={(event) => setForm({ ...form, admissionYear: event.target.value })}
                    placeholder="2026"
                    className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 px-3 text-sm outline-none focus:border-blue-400"
                  />
                </label>

                <label className="text-sm font-medium text-slate-700">
                  Semester
                  <select
                    value={form.semester}
                    onChange={(event) => setForm({ ...form, semester: event.target.value })}
                    className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 bg-white px-3 text-sm"
                  >
                    {semesters.map((semester) => <option key={semester}>{semester}</option>)}
                  </select>
                </label>

                <label className="text-sm font-medium text-slate-700">
                  Shift
                  <select
                    value={form.shift}
                    onChange={(event) => setForm({ ...form, shift: event.target.value })}
                    className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 bg-white px-3 text-sm"
                  >
                    <option>First Shift</option>
                    <option>Second Shift</option>
                  </select>
                </label>

                <label className="text-sm font-medium text-slate-700">
                  Division
                  <select
                    value={form.division}
                    onChange={(event) => setForm({ ...form, division: event.target.value })}
                    className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 bg-white px-3 text-sm"
                  >
                    <option>A</option>
                    <option>B</option>
                    <option>C</option>
                  </select>
                </label>

                <label className="text-sm font-medium text-slate-700">
                  Student status
                  <select
                    value={form.status}
                    onChange={(event) => setForm({ ...form, status: event.target.value as StudentStatus })}
                    className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 bg-white px-3 text-sm"
                  >
                    <option>Active</option>
                    <option>Inactive</option>
                    <option>Graduated</option>
                  </select>
                </label>
              </div>

              <label className="block text-sm font-medium text-slate-700">
                Address
                <textarea
                  rows={2}
                  value={form.address}
                  onChange={(event) => setForm({ ...form, address: event.target.value })}
                  placeholder="City or address"
                  className="mt-1.5 w-full rounded-lg border border-slate-200 p-3 text-sm outline-none focus:border-blue-400"
                />
              </label>

              <div className="flex flex-wrap justify-end gap-2 border-t border-slate-100 pt-4">
                <button
                  type="button"
                  onClick={() => setModal(null)}
                  className="rounded-lg border border-slate-200 px-4 py-2.5 text-sm font-semibold text-slate-600 hover:bg-slate-50"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="inline-flex items-center gap-2 rounded-lg bg-blue-700 px-4 py-2.5 text-sm font-semibold text-white hover:bg-blue-800"
                >
                  <Check className="h-4 w-4" />
                  {modal === 'edit' ? 'Save Changes' : 'Add Student'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Student profile */}
      {modal === 'view' && selectedStudent && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/40 p-4">
          <div className="max-h-[90vh] w-full max-w-lg overflow-y-auto rounded-2xl bg-white p-6 shadow-2xl">
            <div className="flex items-start justify-between gap-3">
              <div className="flex items-center gap-3">
                <div className="flex h-14 w-14 items-center justify-center rounded-2xl bg-gradient-to-br from-blue-100 to-violet-100 text-lg font-bold text-blue-800">
                  {initials(selectedStudent.name)}
                </div>
                <div>
                  <h2 className="text-xl font-bold text-slate-900">{selectedStudent.name}</h2>
                  <p className="mt-1 text-sm text-slate-500">{selectedStudent.enrollment}</p>
                  <span className={`mt-2 inline-flex rounded-full px-2.5 py-1 text-xs font-semibold ring-1 ring-inset ${statusStyles[selectedStudent.status]}`}>
                    {selectedStudent.status}
                  </span>
                </div>
              </div>
              <button
                type="button"
                onClick={() => setModal(null)}
                aria-label="Close profile"
                className="rounded-lg p-2 text-slate-500 hover:bg-slate-100"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <div className="mt-6 space-y-3">
              {[
                { label: 'Roll number', value: selectedStudent.rollNumber, icon: GraduationCap },
                { label: 'Email', value: selectedStudent.email, icon: Mail },
                { label: 'Phone', value: selectedStudent.phone || 'Not provided', icon: Phone },
                { label: 'Semester', value: selectedStudent.semester, icon: BookOpen },
                { label: 'Shift and division', value: `${selectedStudent.shift} · Division ${selectedStudent.division}`, icon: Users },
                { label: 'Admission year', value: selectedStudent.admissionYear, icon: CalendarDays },
                { label: 'Address', value: selectedStudent.address || 'Not provided', icon: UserRound },
              ].map((item) => {
                const Icon = item.icon;

                return (
                  <div key={item.label} className="flex items-start gap-3 rounded-xl bg-slate-50 p-3">
                    <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg bg-white text-slate-600 shadow-sm">
                      <Icon className="h-4 w-4" />
                    </div>
                    <div className="min-w-0">
                      <p className="text-xs text-slate-500">{item.label}</p>
                      <p className="mt-1 break-words text-sm font-semibold text-slate-800">{item.value}</p>
                    </div>
                  </div>
                );
              })}
            </div>

            <div className="mt-6 flex flex-wrap justify-end gap-2">
              <button
                type="button"
                onClick={() => openEdit(selectedStudent)}
                className="inline-flex items-center gap-2 rounded-lg border border-blue-200 px-4 py-2.5 text-sm font-semibold text-blue-700 hover:bg-blue-50"
              >
                <Pencil className="h-4 w-4" />
                Edit Profile
              </button>
              <button
                type="button"
                onClick={() => setModal(null)}
                className="rounded-lg bg-blue-700 px-4 py-2.5 text-sm font-semibold text-white hover:bg-blue-800"
              >
                Close
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Bulk status dialog */}
      {modal === 'bulk' && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/40 p-4">
          <div className="w-full max-w-md rounded-2xl bg-white p-6 shadow-2xl">
            <div className="flex items-start justify-between gap-3">
              <div>
                <h2 className="text-xl font-bold text-slate-900">Bulk status update</h2>
                <p className="mt-1 text-sm text-slate-500">
                  Update {selectedIds.length} selected preview record(s).
                </p>
              </div>
              <button
                type="button"
                onClick={() => setModal(null)}
                aria-label="Close bulk status dialog"
                className="rounded-lg p-2 text-slate-500 hover:bg-slate-100"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <label className="mt-5 block text-sm font-medium text-slate-700">
              New status
              <select
                value={bulkStatus}
                onChange={(event) => setBulkStatus(event.target.value as StudentStatus)}
                className="mt-2 h-11 w-full rounded-lg border border-slate-200 bg-white px-3 text-sm"
              >
                <option>Active</option>
                <option>Inactive</option>
                <option>Graduated</option>
              </select>
            </label>

            <div className="mt-6 flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setModal(null)}
                className="rounded-lg border border-slate-200 px-4 py-2.5 text-sm font-semibold text-slate-600 hover:bg-slate-50"
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={applyBulkStatus}
                className="rounded-lg bg-blue-700 px-4 py-2.5 text-sm font-semibold text-white hover:bg-blue-800"
              >
                Apply to Selected
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
