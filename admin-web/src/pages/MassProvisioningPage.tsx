
import { useMemo, useRef, useState, type ChangeEvent, type FormEvent } from 'react';
import {
  Users,
  UserPlus,
  CheckCircle2,
  AlertTriangle,
  Clock3,
  Upload,
  Download,
  Search,
  FileText,
  BarChart3,
  GraduationCap,
  X,
  Eye,
  RefreshCw,
  ShieldCheck,
  Mail,
  CalendarDays,
  Filter,
  ChevronDown,
  CircleCheck,
  CircleX,
  Info,
} from 'lucide-react';

type StudentRecord = {
  id: string;
  name: string;
  rollNumber: string;
  enrollmentNumber: string;
  email: string;
  semester: string;
  shift: string;
  status: 'Pending' | 'Created' | 'Failed';
};

const initialRecords: StudentRecord[] = [
  { id: '1', name: 'Aarav Sharma', rollNumber: 'IT501', enrollmentNumber: 'EN25IT001', email: 'aarav.sharma@example.com', semester: 'Semester 5', shift: 'First Shift', status: 'Created' },
  { id: '2', name: 'Ananya Patel', rollNumber: 'IT502', enrollmentNumber: 'EN25IT002', email: 'ananya.patel@example.com', semester: 'Semester 5', shift: 'Second Shift', status: 'Created' },
  { id: '3', name: 'Rohan Mehta', rollNumber: 'IT503', enrollmentNumber: 'EN25IT003', email: 'rohan.mehta@example.com', semester: 'Semester 5', shift: 'First Shift', status: 'Pending' },
  { id: '4', name: 'Priya Desai', rollNumber: 'IT504', enrollmentNumber: 'EN25IT004', email: 'priya.desai@example.com', semester: 'Semester 4', shift: 'Second Shift', status: 'Failed' },
  { id: '5', name: 'Sara Khan', rollNumber: 'IT401', enrollmentNumber: 'EN25IT005', email: 'sara.khan@example.com', semester: 'Semester 4', shift: 'First Shift', status: 'Created' },
];

const semesterColors = [
  'bg-blue-500',
  'bg-violet-500',
  'bg-cyan-500',
  'bg-amber-500',
  'bg-emerald-500',
  'bg-rose-400',
];

const tabs = ['All Records', 'Created', 'Pending', 'Failed'];

function downloadCSV(filename: string, content: string) {
  const blob = new Blob([content], { type: 'text/csv;charset=utf-8;' });
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = filename;
  link.click();
  URL.revokeObjectURL(url);
}

function escapeCSV(value: string) {
  return `"${value.replace(/"/g, '""')}"`;
}

export function MassProvisioningPage() {
  const [records, setRecords] = useState<StudentRecord[]>(initialRecords);
  const [activeTab, setActiveTab] = useState('All Records');
  const [search, setSearch] = useState('');
  const [semesterFilter, setSemesterFilter] = useState('All Semesters');
  const [shiftFilter, setShiftFilter] = useState('All Shifts');
  const [showFilters, setShowFilters] = useState(false);
  const [selectedRecord, setSelectedRecord] = useState<StudentRecord | null>(null);
  const [message, setMessage] = useState('');
  const [messageType, setMessageType] = useState<'success' | 'error' | 'info'>('info');
  const [fileName, setFileName] = useState('');
  const [uploadSummary, setUploadSummary] = useState('');
  const [dragging, setDragging] = useState(false);
  const fileInputRef = useRef<HTMLInputElement>(null);

  const created = records.filter((record) => record.status === 'Created').length;
  const pending = records.filter((record) => record.status === 'Pending').length;
  const failed = records.filter((record) => record.status === 'Failed').length;

  const filteredRecords = useMemo(() => {
    const query = search.trim().toLowerCase();

    return records.filter((record) => {
      const matchesTab =
        activeTab === 'All Records' || record.status === activeTab;

      const matchesSearch = [
        record.name,
        record.rollNumber,
        record.enrollmentNumber,
        record.email,
      ].some((value) => value.toLowerCase().includes(query));

      const matchesSemester =
        semesterFilter === 'All Semesters' ||
        record.semester === semesterFilter;

      const matchesShift =
        shiftFilter === 'All Shifts' || record.shift === shiftFilter;

      return matchesTab && matchesSearch && matchesSemester && matchesShift;
    });
  }, [records, activeTab, search, semesterFilter, shiftFilter]);

  const semesterCounts = useMemo(
    () =>
      [1, 2, 3, 4, 5, 6].map((number) => ({
        name: `Semester ${number}`,
        count: records.filter((record) => record.semester === `Semester ${number}`).length,
      })),
    [records]
  );

  const maxSemesterCount = Math.max(1, ...semesterCounts.map((item) => item.count));
  const total = records.length;
  const progress = total ? Math.round((created / total) * 100) : 0;
  const createdPercent = total ? Math.round((created / total) * 100) : 0;
  const pendingPercent = total ? Math.round((pending / total) * 100) : 0;
  const failedPercent = total ? Math.round((failed / total) * 100) : 0;

  function showMessage(text: string, type: 'success' | 'error' | 'info' = 'info') {
    setMessage(text);
    setMessageType(type);
  }

  function downloadTemplate() {
    const content = [
      'Name,Roll Number,Enrollment Number,Email,Semester,Shift',
      'Example Student,IT501,EN25IT001,student@example.com,Semester 5,First Shift',
    ].join('\n');

    downloadCSV('mygpm-student-template.csv', content);
    showMessage('Sample CSV template downloaded.', 'success');
  }

  function exportRecords() {
    const headers = [
      'Name',
      'Roll Number',
      'Enrollment Number',
      'Email',
      'Semester',
      'Shift',
      'Status',
    ];

    const rows = filteredRecords.map((record) => [
      record.name,
      record.rollNumber,
      record.enrollmentNumber,
      record.email,
      record.semester,
      record.shift,
      record.status,
    ]);

    const content = [headers, ...rows]
      .map((row) => row.map((value) => escapeCSV(String(value))).join(','))
      .join('\n');

    downloadCSV('mygpm-provisioning-preview.csv', content);
    showMessage('Filtered records exported to CSV.', 'success');
  }

  function parseCSVLine(line: string): string[] {
    const values: string[] = [];
    let value = '';
    let insideQuotes = false;

    for (let i = 0; i < line.length; i++) {
      const char = line[i];

      if (char === '"' && line[i + 1] === '"' && insideQuotes) {
        value += '"';
        i++;
      } else if (char === '"') {
        insideQuotes = !insideQuotes;
      } else if (char === ',' && !insideQuotes) {
        values.push(value.trim());
        value = '';
      } else {
        value += char;
      }
    }

    values.push(value.trim());
    return values;
  }

  async function handleFile(file?: File) {
    if (!file) return;

    if (!/\.(csv|txt)$/i.test(file.name)) {
      showMessage('Please choose a CSV file. Excel files are not supported by this preview.', 'error');
      return;
    }

    try {
      const text = await file.text();
      const lines = text.split(/\r?\n/).filter((line) => line.trim());

      if (lines.length < 2) {
        showMessage('The file has no student rows. Add records below the header row.', 'error');
        return;
      }

      const headers = parseCSVLine(lines[0]).map((header) =>
        header.trim().toLowerCase().replace(/[^a-z0-9]/g, '')
      );

      const aliases: Record<string, string[]> = {
        name: ['name', 'fullname', 'studentname'],
        rollNumber: ['rollnumber', 'rollno', 'roll'],
        enrollmentNumber: ['enrollmentnumber', 'enrollmentno', 'enrollment', 'enrolmentnumber'],
        email: ['email', 'emailaddress'],
        semester: ['semester', 'term'],
        shift: ['shift'],
      };

      const indexes: Record<string, number> = {};

      for (const [field, names] of Object.entries(aliases)) {
        indexes[field] = headers.findIndex((header) => names.includes(header));
      }

      const missing = Object.entries(indexes)
        .filter(([, index]) => index === -1)
        .map(([field]) => field);

      if (missing.length) {
        showMessage(
          `Missing columns: ${missing.join(', ')}. Download the template and use its headers.`,
          'error'
        );
        return;
      }

      const existingEnrollments = new Set(
        records.map((record) => record.enrollmentNumber.toLowerCase())
      );

      const existingEmails = new Set(
        records.map((record) => record.email.toLowerCase())
      );

      const parsed: StudentRecord[] = [];
      let skipped = 0;

      for (const line of lines.slice(1)) {
        const cells = parseCSVLine(line);
        const get = (field: string) => cells[indexes[field]]?.trim() ?? '';

        const name = get('name');
        const rollNumber = get('rollNumber');
        const enrollmentNumber = get('enrollmentNumber');
        const email = get('email');
        const semester = get('semester');
        const rawShift = get('shift');

        if (!name || !rollNumber || !enrollmentNumber || !email || !semester || !rawShift) {
          skipped++;
          continue;
        }

        if (
          existingEnrollments.has(enrollmentNumber.toLowerCase()) ||
          existingEmails.has(email.toLowerCase())
        ) {
          skipped++;
          continue;
        }

        if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
          skipped++;
          continue;
        }

        const semesterMatch = semester.match(/\d+/);
        const normalizedSemester = semesterMatch
          ? `Semester ${semesterMatch[0]}`
          : semester;

        const shift = /second/i.test(rawShift) ? 'Second Shift' : 'First Shift';

        parsed.push({
          id: `${Date.now()}-${parsed.length}`,
          name,
          rollNumber,
          enrollmentNumber,
          email,
          semester: normalizedSemester,
          shift,
          status: 'Pending',
        });

        existingEnrollments.add(enrollmentNumber.toLowerCase());
        existingEmails.add(email.toLowerCase());
      }

      if (parsed.length === 0) {
        showMessage('No valid new records found. Check your CSV data and duplicate entries.', 'error');
        return;
      }

      setRecords((current) => [...parsed, ...current]);
      setFileName(file.name);
      setUploadSummary(`${parsed.length} records previewed${skipped ? ` · ${skipped} rows skipped` : ''}`);
      setActiveTab('All Records');
      setSearch('');
      showMessage(
        `${parsed.length} student records imported into the local preview. No accounts were created.`,
        'success'
      );
    } catch {
      showMessage('Unable to read this file. Please try another CSV file.', 'error');
    }
  }

  function onFileChange(event: ChangeEvent<HTMLInputElement>) {
    void handleFile(event.target.files?.[0]);
    event.target.value = '';
  }

  function onDrop(event: React.DragEvent<HTMLDivElement>) {
    event.preventDefault();
    setDragging(false);
    void handleFile(event.dataTransfer.files?.[0]);
  }

  function resetPreview() {
    if (!window.confirm('Reset the local preview and remove imported sample records?')) return;

    setRecords(initialRecords);
    setFileName('');
    setUploadSummary('');
    setSearch('');
    setSemesterFilter('All Semesters');
    setShiftFilter('All Shifts');
    setActiveTab('All Records');
    showMessage('Local preview reset to the original sample records.', 'success');
  }

  const statusStyle = (status: StudentRecord['status']) => {
    if (status === 'Created') return 'bg-emerald-50 text-emerald-700 ring-emerald-200';
    if (status === 'Failed') return 'bg-rose-50 text-rose-700 ring-rose-200';
    return 'bg-blue-50 text-blue-700 ring-blue-200';
  };

  return (
    <div className="min-h-screen bg-[#f5f7fc] px-4 py-6 sm:px-6 lg:px-8">
      <div className="mx-auto max-w-[1500px] space-y-6">

        <header className="flex flex-col justify-between gap-4 lg:flex-row lg:items-end">
          <div>
            <p className="text-sm font-semibold text-blue-700">Student Management</p>
            <h1 className="mt-1 text-3xl font-bold tracking-tight text-slate-900">
              Mass Provisioning
            </h1>
            <p className="mt-2 max-w-2xl text-sm leading-6 text-slate-500">
              Review student data in bulk, validate records and preview account provisioning.
            </p>
          </div>

          <div className="flex flex-wrap gap-2">
            <button
              type="button"
              onClick={downloadTemplate}
              className="inline-flex items-center justify-center gap-2 rounded-lg border border-slate-300 bg-white px-4 py-2.5 text-sm font-semibold text-slate-700 transition hover:bg-slate-50"
            >
              <Download className="h-4 w-4" />
              Download Template
            </button>
            <button
              type="button"
              onClick={() => fileInputRef.current?.click()}
              className="inline-flex items-center justify-center gap-2 rounded-lg bg-blue-700 px-4 py-2.5 text-sm font-semibold text-white shadow-sm transition hover:bg-blue-800"
            >
              <Upload className="h-4 w-4" />
              Upload Student List
            </button>
          </div>
        </header>

        <div className="flex items-start gap-3 rounded-xl border border-blue-200 bg-blue-50 px-4 py-3.5 text-sm text-blue-900">
          <Info className="mt-0.5 h-5 w-5 shrink-0 text-blue-700" />
          <div>
            <p className="font-semibold">Preview mode enabled</p>
            <p className="mt-0.5 leading-5 text-blue-800">
              This page uses sample records and local CSV previews. It does not create real accounts,
              send login emails or write to Supabase.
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

        {/* Statistics */}
        <section className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
          <article className="rounded-2xl border border-blue-100 bg-gradient-to-br from-blue-50 to-white p-5 shadow-sm">
            <div className="flex items-center justify-between">
              <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-blue-100 text-blue-700">
                <Users className="h-5 w-5" />
              </div>
              <span className="rounded-full bg-blue-100 px-2.5 py-1 text-xs font-semibold text-blue-700">
                All records
              </span>
            </div>
            <p className="mt-4 text-sm font-medium text-slate-500">Total Preview Records</p>
            <p className="mt-1 text-3xl font-bold text-slate-900">{total.toLocaleString()}</p>
            <p className="mt-1 text-xs text-slate-500">Sample and imported preview rows</p>
            <div className="mt-4 h-1.5 overflow-hidden rounded-full bg-blue-100">
              <div className="h-full w-full rounded-full bg-blue-500" />
            </div>
          </article>

          <article className="rounded-2xl border border-violet-100 bg-gradient-to-br from-violet-50 to-white p-5 shadow-sm">
            <div className="flex items-center justify-between">
              <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-violet-100 text-violet-700">
                <UserPlus className="h-5 w-5" />
              </div>
              <span className="rounded-full bg-violet-100 px-2.5 py-1 text-xs font-semibold text-violet-700">
                {createdPercent}%
              </span>
            </div>
            <p className="mt-4 text-sm font-medium text-slate-500">Created Status</p>
            <p className="mt-1 text-3xl font-bold text-slate-900">{created}</p>
            <p className="mt-1 text-xs text-slate-500">Illustrative existing statuses</p>
            <div className="mt-4 h-1.5 overflow-hidden rounded-full bg-violet-100">
              <div className="h-full rounded-full bg-violet-500 transition-all" style={{ width: `${createdPercent}%` }} />
            </div>
          </article>

          <article className="rounded-2xl border border-emerald-100 bg-gradient-to-br from-emerald-50 to-white p-5 shadow-sm">
            <div className="flex items-center justify-between">
              <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-emerald-100 text-emerald-700">
                <Clock3 className="h-5 w-5" />
              </div>
              <span className="rounded-full bg-emerald-100 px-2.5 py-1 text-xs font-semibold text-emerald-700">
                {pendingPercent}%
              </span>
            </div>
            <p className="mt-4 text-sm font-medium text-slate-500">Pending Review</p>
            <p className="mt-1 text-3xl font-bold text-slate-900">{pending}</p>
            <p className="mt-1 text-xs text-slate-500">Waiting for review in this preview</p>
            <div className="mt-4 h-1.5 overflow-hidden rounded-full bg-emerald-100">
              <div className="h-full rounded-full bg-emerald-500 transition-all" style={{ width: `${pendingPercent}%` }} />
            </div>
          </article>

          <article className="rounded-2xl border border-rose-100 bg-gradient-to-br from-rose-50 to-white p-5 shadow-sm">
            <div className="flex items-center justify-between">
              <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-rose-100 text-rose-700">
                <AlertTriangle className="h-5 w-5" />
              </div>
              <span className="rounded-full bg-rose-100 px-2.5 py-1 text-xs font-semibold text-rose-700">
                {failedPercent}%
              </span>
            </div>
            <p className="mt-4 text-sm font-medium text-slate-500">Failed Status</p>
            <p className="mt-1 text-3xl font-bold text-slate-900">{failed}</p>
            <p className="mt-1 text-xs text-slate-500">Sample records marked failed</p>
            <div className="mt-4 h-1.5 overflow-hidden rounded-full bg-rose-100">
              <div className="h-full rounded-full bg-rose-500 transition-all" style={{ width: `${failedPercent}%` }} />
            </div>
          </article>
        </section>

        {/* Charts and upload */}
        <section className="grid gap-5 xl:grid-cols-5">
          <article className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6 xl:col-span-3">
            <div className="flex items-center gap-3">
              <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-blue-100 text-blue-700">
                <BarChart3 className="h-5 w-5" />
              </div>
              <div>
                <h2 className="font-bold text-slate-900">Provisioning overview</h2>
                <p className="mt-1 text-xs text-slate-500">Status breakdown of preview records</p>
              </div>
            </div>

            <div className="mt-6 grid gap-6 sm:grid-cols-2 sm:items-center">
              <div className="flex justify-center">
                <div
                  className="relative h-44 w-44 rounded-full"
                  style={{
                    background: `conic-gradient(#10b981 0% ${createdPercent}%, #3b82f6 ${createdPercent}% ${createdPercent + pendingPercent}%, #f43f5e ${createdPercent + pendingPercent}% 100%)`,
                  }}
                >
                  <div className="absolute inset-5 flex flex-col items-center justify-center rounded-full bg-white">
                    <span className="text-3xl font-bold text-slate-900">{total}</span>
                    <span className="mt-1 text-xs text-slate-500">Total records</span>
                  </div>
                </div>
              </div>

              <div className="space-y-4">
                {[
                  { label: 'Created', count: created, color: 'bg-emerald-500', percent: createdPercent },
                  { label: 'Pending', count: pending, color: 'bg-blue-500', percent: pendingPercent },
                  { label: 'Failed', count: failed, color: 'bg-rose-500', percent: failedPercent },
                ].map((item) => (
                  <div key={item.label}>
                    <div className="flex items-center justify-between gap-3">
                      <div className="flex items-center gap-2">
                        <span className={`h-2.5 w-2.5 rounded-full ${item.color}`} />
                        <span className="text-sm text-slate-600">{item.label}</span>
                      </div>
                      <span className="text-sm font-bold text-slate-800">
                        {item.count} <span className="font-normal text-slate-400">({item.percent}%)</span>
                      </span>
                    </div>
                    <div className="mt-2 h-2 overflow-hidden rounded-full bg-slate-100">
                      <div className={`h-full rounded-full ${item.color} transition-all`} style={{ width: `${item.percent}%` }} />
                    </div>
                  </div>
                ))}
              </div>
            </div>

            <div className="mt-6 rounded-xl bg-slate-50 px-4 py-3 text-xs leading-5 text-slate-500">
              Statuses are for demonstration only. Uploading a CSV adds records to this page's local preview.
            </div>
          </article>

          <article className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6 xl:col-span-2">
            <div className="flex items-center gap-3">
              <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-violet-100 text-violet-700">
                <GraduationCap className="h-5 w-5" />
              </div>
              <div>
                <h2 className="font-bold text-slate-900">Students by semester</h2>
                <p className="mt-1 text-xs text-slate-500">Based on currently visible preview records</p>
              </div>
            </div>

            <div className="mt-7 space-y-4">
              {semesterCounts.map((item, index) => (
                <div key={item.name}>
                  <div className="mb-1.5 flex items-center justify-between gap-3">
                    <span className="text-xs font-medium text-slate-600">{item.name}</span>
                    <span className="text-xs font-bold text-slate-800">{item.count}</span>
                  </div>
                  <div className="h-3 overflow-hidden rounded-full bg-slate-100">
                    <div
                      className={`h-full rounded-full ${semesterColors[index]} transition-all duration-500`}
                      style={{ width: `${(item.count / maxSemesterCount) * 100}%` }}
                    />
                  </div>
                </div>
              ))}
            </div>
          </article>
        </section>

        {/* Upload workflow */}
        <section className="grid gap-5 xl:grid-cols-5">
          <article className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6 xl:col-span-2">
            <div className="flex items-center gap-3">
              <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-indigo-100 text-indigo-700">
                <Upload className="h-5 w-5" />
              </div>
              <div>
                <h2 className="font-bold text-slate-900">Upload student list</h2>
                <p className="mt-1 text-xs text-slate-500">Import a CSV for local preview</p>
              </div>
            </div>

            <input
              ref={fileInputRef}
              type="file"
              accept=".csv,.txt,text/csv,text/plain"
              onChange={onFileChange}
              className="hidden"
            />

            <div
              onDragOver={(event) => {
                event.preventDefault();
                setDragging(true);
              }}
              onDragLeave={() => setDragging(false)}
              onDrop={onDrop}
              className={`mt-5 flex min-h-44 flex-col items-center justify-center rounded-xl border-2 border-dashed p-5 text-center transition ${
                dragging
                  ? 'border-blue-500 bg-blue-50'
                  : 'border-violet-200 bg-gradient-to-br from-violet-50/70 to-blue-50/40'
              }`}
            >
              <div className="flex h-12 w-12 items-center justify-center rounded-xl bg-white text-violet-700 shadow-sm">
                <FileText className="h-6 w-6" />
              </div>
              <p className="mt-3 text-sm font-semibold text-slate-800">
                {fileName || 'Drop your CSV file here'}
              </p>
              <p className="mt-1 text-xs text-slate-500">
                CSV files only · Use the provided template
              </p>
              {uploadSummary && (
                <p className="mt-2 text-xs font-medium text-emerald-700">{uploadSummary}</p>
              )}
              <button
                type="button"
                onClick={() => fileInputRef.current?.click()}
                className="mt-4 rounded-lg border border-violet-200 bg-white px-4 py-2 text-xs font-semibold text-violet-700 hover:bg-violet-50"
              >
                Choose CSV File
              </button>
            </div>

            <div className="mt-4 flex items-start gap-2 rounded-lg border border-blue-100 bg-blue-50 p-3">
              <Info className="mt-0.5 h-4 w-4 shrink-0 text-blue-700" />
              <p className="text-xs leading-5 text-blue-800">
                Expected columns: Name, Roll Number, Enrollment Number, Email, Semester, Shift.
                New rows will be marked Pending.
              </p>
            </div>

            <button
              type="button"
              onClick={downloadTemplate}
              className="mt-4 inline-flex items-center gap-2 text-sm font-semibold text-blue-700 hover:underline"
            >
              <Download className="h-4 w-4" />
              Download sample CSV template
            </button>
          </article>

          <article className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6 xl:col-span-3">
            <div className="flex flex-wrap items-center justify-between gap-3">
              <div>
                <h2 className="font-bold text-slate-900">Provisioning workflow</h2>
                <p className="mt-1 text-xs text-slate-500">A visual guide to the intended process</p>
              </div>
              <span className="rounded-full bg-blue-50 px-3 py-1.5 text-xs font-semibold text-blue-700">
                Preview only
              </span>
            </div>

            <div className="mt-7">
              <div className="flex items-center justify-between gap-3">
                <span className="text-sm font-medium text-slate-600">Created status share</span>
                <span className="text-sm font-bold text-emerald-700">{progress}%</span>
              </div>
              <div className="mt-3 h-3 overflow-hidden rounded-full bg-slate-100">
                <div
                  className="h-full rounded-full bg-gradient-to-r from-emerald-400 to-teal-500 transition-all duration-500"
                  style={{ width: `${progress}%` }}
                />
              </div>
            </div>

            <div className="mt-8 grid grid-cols-2 gap-4 sm:grid-cols-4">
              {[
                { title: 'CSV Upload', description: 'Select file', icon: Upload, color: 'bg-blue-100 text-blue-700', step: '01' },
                { title: 'Validation', description: 'Check columns', icon: ShieldCheck, color: 'bg-violet-100 text-violet-700', step: '02' },
                { title: 'Account Creation', description: 'Backend required', icon: UserPlus, color: 'bg-emerald-100 text-emerald-700', step: '03' },
                { title: 'Notifications', description: 'Backend required', icon: Mail, color: 'bg-amber-100 text-amber-700', step: '04' },
              ].map((item) => {
                const Icon = item.icon;

                return (
                  <div key={item.title} className="relative rounded-xl border border-slate-100 bg-slate-50/70 p-4">
                    <div className="flex items-center justify-between gap-2">
                      <div className={`flex h-10 w-10 items-center justify-center rounded-xl ${item.color}`}>
                        <Icon className="h-5 w-5" />
                      </div>
                      <span className="text-xs font-bold text-slate-300">{item.step}</span>
                    </div>
                    <p className="mt-4 text-sm font-semibold text-slate-800">{item.title}</p>
                    <p className="mt-1 text-xs leading-5 text-slate-500">{item.description}</p>
                  </div>
                );
              })}
            </div>

            <div className="mt-5 flex items-start gap-3 rounded-xl bg-amber-50 p-4">
              <AlertTriangle className="mt-0.5 h-5 w-5 shrink-0 text-amber-700" />
              <div>
                <p className="text-sm font-semibold text-amber-900">Real provisioning is not enabled</p>
                <p className="mt-1 text-xs leading-5 text-amber-800">
                  Creating Supabase accounts, assigning roles and sending credentials require the approved backend workflow.
                </p>
              </div>
            </div>
          </article>
        </section>

        {/* Records table */}
        <section className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm">
          <div className="border-b border-slate-100 p-5 sm:p-6">
            <div className="flex flex-col justify-between gap-4 lg:flex-row lg:items-center">
              <div>
                <h2 className="text-lg font-bold text-slate-900">Student records</h2>
                <p className="mt-1 text-sm text-slate-500">
                  Search, filter and inspect sample or imported records.
                </p>
              </div>

              <div className="flex flex-wrap gap-2">
                <button
                  type="button"
                  onClick={() => setShowFilters((value) => !value)}
                  className={`inline-flex items-center gap-2 rounded-lg border px-3 py-2.5 text-sm font-medium ${
                    showFilters
                      ? 'border-blue-300 bg-blue-50 text-blue-700'
                      : 'border-slate-200 bg-white text-slate-600 hover:bg-slate-50'
                  }`}
                >
                  <Filter className="h-4 w-4" />
                  Filters
                  <ChevronDown className={`h-4 w-4 transition ${showFilters ? 'rotate-180' : ''}`} />
                </button>
                <button
                  type="button"
                  onClick={exportRecords}
                  className="inline-flex items-center gap-2 rounded-lg border border-slate-200 bg-white px-3 py-2.5 text-sm font-medium text-slate-600 hover:bg-slate-50"
                >
                  <Download className="h-4 w-4" />
                  Export CSV
                </button>
                <button
                  type="button"
                  onClick={resetPreview}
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
                  placeholder="Search name, roll number, enrollment or email..."
                  className="h-11 w-full rounded-lg border border-slate-200 pl-10 pr-3 text-sm outline-none focus:border-blue-400"
                />
              </div>
              <span className="text-xs text-slate-500">
                Showing {filteredRecords.length} of {records.length} records
              </span>
            </div>

            {showFilters && (
              <div className="mt-4 grid gap-3 rounded-xl bg-slate-50 p-4 sm:grid-cols-2">
                <label className="text-xs font-semibold text-slate-600">
                  Semester
                  <select
                    value={semesterFilter}
                    onChange={(event) => setSemesterFilter(event.target.value)}
                    className="mt-2 h-10 w-full rounded-lg border border-slate-200 bg-white px-3 text-sm font-normal"
                  >
                    <option>All Semesters</option>
                    {[1, 2, 3, 4, 5, 6].map((number) => (
                      <option key={number}>Semester {number}</option>
                    ))}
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
              </div>
            )}

            <div className="mt-5 flex gap-1 overflow-x-auto border-b border-slate-100">
              {tabs.map((tab) => {
                const count =
                  tab === 'All Records'
                    ? records.length
                    : records.filter((record) => record.status === tab).length;

                return (
                  <button
                    key={tab}
                    type="button"
                    onClick={() => setActiveTab(tab)}
                    className={`flex shrink-0 items-center gap-2 border-b-2 px-3 py-3 text-sm font-semibold transition ${
                      activeTab === tab
                        ? 'border-blue-600 text-blue-700'
                        : 'border-transparent text-slate-500 hover:text-slate-800'
                    }`}
                  >
                    {tab}
                    <span className={`rounded-full px-2 py-0.5 text-[11px] ${
                      activeTab === tab ? 'bg-blue-100 text-blue-700' : 'bg-slate-100 text-slate-500'
                    }`}>
                      {count}
                    </span>
                  </button>
                );
              })}
            </div>
          </div>

          <div className="overflow-x-auto">
            <table className="w-full min-w-[1000px] text-left text-sm">
              <thead className="bg-slate-50 text-xs uppercase tracking-wide text-slate-500">
                <tr>
                  <th className="px-5 py-4 font-semibold">Student</th>
                  <th className="px-4 py-4 font-semibold">Roll Number</th>
                  <th className="px-4 py-4 font-semibold">Enrollment</th>
                  <th className="px-4 py-4 font-semibold">Semester</th>
                  <th className="px-4 py-4 font-semibold">Shift</th>
                  <th className="px-4 py-4 font-semibold">Status</th>
                  <th className="px-5 py-4 text-right font-semibold">Action</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {filteredRecords.map((record) => (
                  <tr key={record.id} className="transition hover:bg-blue-50/40">
                    <td className="px-5 py-4">
                      <div className="flex items-center gap-3">
                        <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-gradient-to-br from-blue-100 to-violet-100 text-sm font-bold text-blue-800">
                          {record.name.split(' ').map((part) => part[0]).join('').slice(0, 2).toUpperCase()}
                        </div>
                        <div>
                          <p className="font-semibold text-slate-800">{record.name}</p>
                          <p className="mt-1 text-xs text-slate-500">{record.email}</p>
                        </div>
                      </div>
                    </td>
                    <td className="px-4 py-4 font-medium text-slate-700">{record.rollNumber}</td>
                    <td className="px-4 py-4 text-slate-600">{record.enrollmentNumber}</td>
                    <td className="px-4 py-4 text-slate-600">{record.semester}</td>
                    <td className="px-4 py-4 text-slate-600">{record.shift}</td>
                    <td className="px-4 py-4">
                      <span className={`inline-flex items-center gap-1.5 rounded-full px-2.5 py-1.5 text-xs font-semibold ring-1 ring-inset ${statusStyle(record.status)}`}>
                        {record.status === 'Created' ? (
                          <CircleCheck className="h-3.5 w-3.5" />
                        ) : record.status === 'Failed' ? (
                          <CircleX className="h-3.5 w-3.5" />
                        ) : (
                          <Clock3 className="h-3.5 w-3.5" />
                        )}
                        {record.status}
                      </span>
                    </td>
                    <td className="px-5 py-4 text-right">
                      <button
                        type="button"
                        onClick={() => setSelectedRecord(record)}
                        className="inline-flex items-center gap-1.5 rounded-lg border border-slate-200 bg-white px-3 py-2 text-xs font-semibold text-slate-600 transition hover:border-blue-200 hover:bg-blue-50 hover:text-blue-700"
                      >
                        <Eye className="h-3.5 w-3.5" />
                        View
                      </button>
                    </td>
                  </tr>
                ))}

                {filteredRecords.length === 0 && (
                  <tr>
                    <td colSpan={7} className="px-5 py-14 text-center">
                      <Users className="mx-auto h-9 w-9 text-slate-300" />
                      <p className="mt-3 font-semibold text-slate-700">No records found</p>
                      <p className="mt-1 text-sm text-slate-500">Try another search or clear your filters.</p>
                      <button
                        type="button"
                        onClick={() => {
                          setSearch('');
                          setActiveTab('All Records');
                          setSemesterFilter('All Semesters');
                          setShiftFilter('All Shifts');
                        }}
                        className="mt-3 text-sm font-semibold text-blue-700 hover:underline"
                      >
                        Clear all filters
                      </button>
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>

          <div className="flex flex-col justify-between gap-2 border-t border-slate-100 bg-slate-50/70 px-5 py-4 text-xs text-slate-500 sm:flex-row sm:items-center">
            <span>Local preview · No live accounts have been created</span>
            <span>{filteredRecords.length} matching records</span>
          </div>
        </section>

        {/* Feature cards */}
        <section className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
          {[
            { title: 'Data Validation', description: 'Check required columns and skip incomplete or duplicate rows.', icon: ShieldCheck, color: 'bg-blue-100 text-blue-700' },
            { title: 'Role Assignment', description: 'Real student role assignment requires backend integration.', icon: UserPlus, color: 'bg-violet-100 text-violet-700' },
            { title: 'Academic Mapping', description: 'Preview semester and shift information from the CSV.', icon: CalendarDays, color: 'bg-amber-100 text-amber-700' },
            { title: 'Email Notifications', description: 'Sending login credentials requires a secure backend workflow.', icon: Mail, color: 'bg-emerald-100 text-emerald-700' },
          ].map((feature) => {
            const Icon = feature.icon;

            return (
              <article key={feature.title} className="flex gap-3 rounded-xl border border-slate-200 bg-white p-4">
                <div className={`flex h-10 w-10 shrink-0 items-center justify-center rounded-xl ${feature.color}`}>
                  <Icon className="h-5 w-5" />
                </div>
                <div>
                  <h3 className="text-sm font-semibold text-slate-800">{feature.title}</h3>
                  <p className="mt-1 text-xs leading-5 text-slate-500">{feature.description}</p>
                </div>
              </article>
            );
          })}
        </section>

        <footer className="flex items-center justify-between border-t border-slate-200 py-4 text-xs text-slate-400">
          <span>MyGPM · Government Polytechnic Mumbai</span>
          <span>Mass Provisioning · UI Preview</span>
        </footer>
      </div>

      {selectedRecord && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/40 p-4">
          <div className="max-h-[90vh] w-full max-w-lg overflow-y-auto rounded-2xl bg-white p-6 shadow-2xl">
            <div className="flex items-start justify-between gap-3">
              <div className="flex items-center gap-3">
                <div className="flex h-12 w-12 items-center justify-center rounded-xl bg-blue-100 text-blue-700">
                  <Users className="h-6 w-6" />
                </div>
                <div>
                  <h2 className="text-xl font-bold text-slate-900">{selectedRecord.name}</h2>
                  <p className="mt-1 text-sm text-slate-500">Preview record details</p>
                </div>
              </div>
              <button
                type="button"
                onClick={() => setSelectedRecord(null)}
                aria-label="Close details"
                className="rounded-lg p-2 text-slate-500 hover:bg-slate-100"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <div className="mt-6 space-y-3">
              {[
                ['Roll Number', selectedRecord.rollNumber],
                ['Enrollment Number', selectedRecord.enrollmentNumber],
                ['Email', selectedRecord.email],
                ['Semester', selectedRecord.semester],
                ['Shift', selectedRecord.shift],
                ['Status', selectedRecord.status],
              ].map(([label, value]) => (
                <div key={label} className="flex flex-col gap-1 rounded-xl bg-slate-50 p-3 sm:flex-row sm:items-center sm:justify-between">
                  <span className="text-sm text-slate-500">{label}</span>
                  <span className="break-all text-sm font-semibold text-slate-800 sm:text-right">{value}</span>
                </div>
              ))}
            </div>

            <div className="mt-6 flex justify-end">
              <button
                type="button"
                onClick={() => setSelectedRecord(null)}
                className="rounded-lg bg-blue-700 px-5 py-2.5 text-sm font-semibold text-white hover:bg-blue-800"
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
