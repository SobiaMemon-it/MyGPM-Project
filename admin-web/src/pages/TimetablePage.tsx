
import { useMemo, useState, type FormEvent } from 'react';
import {
  CalendarDays,
  Clock,
  Users,
  BookOpen,
  MapPin,
  Plus,
  Search,
  Pencil,
  Trash2,
  X,
  ChevronLeft,
  ChevronRight,
  GraduationCap,
  Download,
  CalendarCheck,
  UserRound,
  Layers,
  CheckCircle2,
  AlertCircle,
  RotateCcw,
  Filter,
} from 'lucide-react';

type ClassEntry = {
  id: string;
  day: string;
  start: string;
  end: string;
  subject: string;
  teacher: string;
  semester: string;
  division: string;
  shift: string;
  room: string;
  color: string;
};

const weekdays = ['Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday'];

const timeSlots = [
  { start: '09:00', end: '10:00', label: '09:00 – 10:00' },
  { start: '10:00', end: '11:00', label: '10:00 – 11:00' },
  { start: '11:15', end: '12:15', label: '11:15 – 12:15' },
  { start: '12:15', end: '13:15', label: '12:15 – 13:15' },
  { start: '14:00', end: '15:00', label: '14:00 – 15:00' },
  { start: '15:00', end: '16:00', label: '15:00 – 16:00' },
];

const subjects = [
  'Network Information & Security',
  'Web Development',
  'Database Management',
  'Operating Systems',
  'Computer Networks',
  'Python Programming',
  'Software Engineering',
  'Cybersecurity Fundamentals',
];

const teachers = [
  'Dipali Gosavi',
  'Namrita Ma’am',
  'Prof. Patil',
  'Prof. Shah',
  'Prof. Deshmukh',
  'Prof. Kulkarni',
];

const semesters = ['Semester 1', 'Semester 2', 'Semester 3', 'Semester 4', 'Semester 5', 'Semester 6'];

const subjectColors = [
  { bg: 'bg-blue-100', text: 'text-blue-800', border: 'border-blue-300', dot: 'bg-blue-500' },
  { bg: 'bg-violet-100', text: 'text-violet-800', border: 'border-violet-300', dot: 'bg-violet-500' },
  { bg: 'bg-emerald-100', text: 'text-emerald-800', border: 'border-emerald-300', dot: 'bg-emerald-500' },
  { bg: 'bg-amber-100', text: 'text-amber-800', border: 'border-amber-300', dot: 'bg-amber-500' },
  { bg: 'bg-rose-100', text: 'text-rose-800', border: 'border-rose-300', dot: 'bg-rose-500' },
  { bg: 'bg-cyan-100', text: 'text-cyan-800', border: 'border-cyan-300', dot: 'bg-cyan-500' },
];

const initialEntries: ClassEntry[] = [
  { id: 'TT-001', day: 'Monday', start: '09:00', end: '10:00', subject: 'Network Information & Security', teacher: 'Dipali Gosavi', semester: 'Semester 5', division: 'A', shift: 'First Shift', room: 'Lab 3', color: 'blue' },
  { id: 'TT-002', day: 'Monday', start: '10:00', end: '11:00', subject: 'Web Development', teacher: 'Prof. Patil', semester: 'Semester 5', division: 'A', shift: 'First Shift', room: 'Room 204', color: 'violet' },
  { id: 'TT-003', day: 'Monday', start: '11:15', end: '12:15', subject: 'Database Management', teacher: 'Prof. Shah', semester: 'Semester 5', division: 'A', shift: 'First Shift', room: 'Room 206', color: 'emerald' },
  { id: 'TT-004', day: 'Tuesday', start: '09:00', end: '10:00', subject: 'Operating Systems', teacher: 'Namrita Ma’am', semester: 'Semester 5', division: 'A', shift: 'First Shift', room: 'Room 205', color: 'amber' },
  { id: 'TT-005', day: 'Tuesday', start: '10:00', end: '11:00', subject: 'Network Information & Security', teacher: 'Dipali Gosavi', semester: 'Semester 5', division: 'A', shift: 'First Shift', room: 'Room 207', color: 'blue' },
  { id: 'TT-006', day: 'Wednesday', start: '11:15', end: '12:15', subject: 'Computer Networks', teacher: 'Prof. Deshmukh', semester: 'Semester 5', division: 'A', shift: 'First Shift', room: 'Lab 2', color: 'rose' },
  { id: 'TT-007', day: 'Wednesday', start: '12:15', end: '13:15', subject: 'Web Development', teacher: 'Prof. Patil', semester: 'Semester 5', division: 'A', shift: 'First Shift', room: 'Lab 1', color: 'violet' },
  { id: 'TT-008', day: 'Thursday', start: '09:00', end: '10:00', subject: 'Python Programming', teacher: 'Prof. Kulkarni', semester: 'Semester 5', division: 'A', shift: 'First Shift', room: 'Lab 4', color: 'cyan' },
  { id: 'TT-009', day: 'Thursday', start: '10:00', end: '11:00', subject: 'Database Management', teacher: 'Prof. Shah', semester: 'Semester 5', division: 'A', shift: 'First Shift', room: 'Room 206', color: 'emerald' },
  { id: 'TT-010', day: 'Friday', start: '14:00', end: '15:00', subject: 'Software Engineering', teacher: 'Prof. Patil', semester: 'Semester 5', division: 'A', shift: 'Second Shift', room: 'Room 210', color: 'amber' },
  { id: 'TT-011', day: 'Saturday', start: '09:00', end: '10:00', subject: 'Cybersecurity Fundamentals', teacher: 'Dipali Gosavi', semester: 'Semester 5', division: 'A', shift: 'First Shift', room: 'Lab 3', color: 'rose' },
  { id: 'TT-012', day: 'Tuesday', start: '14:00', end: '15:00', subject: 'Python Programming', teacher: 'Prof. Kulkarni', semester: 'Semester 4', division: 'B', shift: 'Second Shift', room: 'Lab 2', color: 'cyan' },
];

const emptyForm = {
  day: 'Monday',
  start: '09:00',
  end: '10:00',
  subject: subjects[0],
  teacher: teachers[0],
  semester: 'Semester 5',
  division: 'A',
  shift: 'First Shift',
  room: '',
};

function colorForSubject(subject: string) {
  const index = Math.max(0, subjects.indexOf(subject));
  return subjectColors[index % subjectColors.length];
}

function formatTime(time: string) {
  const [hourString, minute] = time.split(':');
  const hour = Number(hourString);
  const suffix = hour >= 12 ? 'PM' : 'AM';
  return `${hour % 12 || 12}:${minute} ${suffix}`;
}

export function TimetablePage() {
  const [entries, setEntries] = useState<ClassEntry[]>(initialEntries);
  const [semesterFilter, setSemesterFilter] = useState('Semester 5');
  const [divisionFilter, setDivisionFilter] = useState('A');
  const [shiftFilter, setShiftFilter] = useState('First Shift');
  const [teacherFilter, setTeacherFilter] = useState('All Teachers');
  const [search, setSearch] = useState('');
  const [activeDay, setActiveDay] = useState('Monday');
  const [modal, setModal] = useState(false);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [selectedEntry, setSelectedEntry] = useState<ClassEntry | null>(null);
  const [form, setForm] = useState({ ...emptyForm });
  const [message, setMessage] = useState('');
  const [messageType, setMessageType] = useState<'success' | 'error'>('success');

  const filteredEntries = useMemo(() => {
    const query = search.trim().toLowerCase();

    return entries.filter((entry) => {
      const matchesSearch = [
        entry.subject,
        entry.teacher,
        entry.room,
        entry.day,
      ].some((value) => value.toLowerCase().includes(query));

      return (
        entry.semester === semesterFilter &&
        entry.division === divisionFilter &&
        entry.shift === shiftFilter &&
        (teacherFilter === 'All Teachers' || entry.teacher === teacherFilter) &&
        matchesSearch
      );
    });
  }, [entries, semesterFilter, divisionFilter, shiftFilter, teacherFilter, search]);

  const totalClasses = filteredEntries.length;
  const uniqueTeachers = new Set(filteredEntries.map((entry) => entry.teacher)).size;
  const uniqueSubjects = new Set(filteredEntries.map((entry) => entry.subject)).size;
  const busiestDay = weekdays
    .map((day) => ({
      day,
      count: filteredEntries.filter((entry) => entry.day === day).length,
    }))
    .sort((a, b) => b.count - a.count)[0];

  const dayEntries = filteredEntries.filter((entry) => entry.day === activeDay);

  function notify(text: string, type: 'success' | 'error' = 'success') {
    setMessage(text);
    setMessageType(type);
  }

  function openAdd() {
    setEditingId(null);
    setForm({ ...emptyForm });
    setModal(true);
  }

  function openEdit(entry: ClassEntry) {
    setEditingId(entry.id);
    setForm({
      day: entry.day,
      start: entry.start,
      end: entry.end,
      subject: entry.subject,
      teacher: entry.teacher,
      semester: entry.semester,
      division: entry.division,
      shift: entry.shift,
      room: entry.room,
    });
    setModal(true);
  }

  function saveEntry(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();

    if (form.start >= form.end) {
      notify('End time must be later than start time.', 'error');
      return;
    }

    const collision = entries.find((entry) =>
      entry.id !== editingId &&
      entry.day === form.day &&
      entry.start < form.end &&
      form.start < entry.end &&
      entry.semester === form.semester &&
      entry.division === form.division &&
      entry.shift === form.shift
    );

    if (collision) {
      notify(`This class overlaps with ${collision.subject} (${collision.start}–${collision.end}).`, 'error');
      return;
    }

    const teacherCollision = entries.find((entry) =>
      entry.id !== editingId &&
      entry.day === form.day &&
      entry.start < form.end &&
      form.start < entry.end &&
      entry.teacher === form.teacher
    );

    if (teacherCollision && !window.confirm(
      `${form.teacher} is already assigned to ${teacherCollision.subject} at that time. Save anyway?`
    )) {
      return;
    }

    const newEntry: ClassEntry = {
      ...form,
      id: editingId ?? `TT-${Date.now().toString().slice(-6)}`,
      color: colorForSubject(form.subject).dot.replace('bg-', ''),
    };

    if (editingId) {
      setEntries((current) => current.map((entry) => entry.id === editingId ? newEntry : entry));
      notify('Timetable entry updated in the local preview.');
    } else {
      setEntries((current) => [...current, newEntry]);
      notify('Class added to the timetable preview.');
    }

    setActiveDay(form.day);
    setModal(false);
    setEditingId(null);
  }

  function deleteEntry(entry: ClassEntry) {
    if (!window.confirm(`Delete ${entry.subject} on ${entry.day}?`)) return;
    setEntries((current) => current.filter((item) => item.id !== entry.id));
    setSelectedEntry(null);
    notify('Class removed from the local timetable preview.');
  }

  function resetPreview() {
    if (!window.confirm('Reset the timetable to its original sample entries?')) return;
    setEntries(initialEntries);
    setActiveDay('Monday');
    setSearch('');
    setTeacherFilter('All Teachers');
    setSemesterFilter('Semester 5');
    setDivisionFilter('A');
    setShiftFilter('First Shift');
    setSelectedEntry(null);
    setModal(false);
    notify('Timetable preview reset.');
  }

  function exportCSV() {
    const rows = [
      ['Day', 'Start', 'End', 'Subject', 'Teacher', 'Semester', 'Division', 'Shift', 'Room'],
      ...filteredEntries.map((entry) => [
        entry.day,
        entry.start,
        entry.end,
        entry.subject,
        entry.teacher,
        entry.semester,
        entry.division,
        entry.shift,
        entry.room,
      ]),
    ];

    const csv = rows
      .map((row) => row.map((value) => `"${value.replace(/"/g, '""')}"`).join(','))
      .join('\r\n');

    const url = URL.createObjectURL(new Blob(['\uFEFF' + csv], { type: 'text/csv;charset=utf-8;' }));
    const link = document.createElement('a');
    link.href = url;
    link.download = 'mygpm-timetable-preview.csv';
    link.click();
    URL.revokeObjectURL(url);
    notify('Filtered timetable exported as CSV.');
  }

  return (
    <div className="min-h-screen bg-[#f5f7fc] px-4 py-6 sm:px-6 lg:px-8">
      <div className="mx-auto max-w-[1500px] space-y-6">

        {/* Header */}
        <header className="flex flex-col justify-between gap-4 lg:flex-row lg:items-end">
          <div>
            <p className="text-sm font-semibold text-blue-700">Academic Operations</p>
            <h1 className="mt-1 text-3xl font-bold tracking-tight text-slate-900">
              Timetable & Teachers
            </h1>
            <p className="mt-2 max-w-2xl text-sm leading-6 text-slate-500">
              Organise classes, allocate teachers, assign rooms and manage the weekly academic schedule.
            </p>
          </div>
          <div className="flex flex-wrap gap-2">
            <button
              type="button"
              onClick={exportCSV}
              className="inline-flex items-center gap-2 rounded-lg border border-slate-200 bg-white px-4 py-2.5 text-sm font-semibold text-slate-700 hover:bg-slate-50"
            >
              <Download className="h-4 w-4" />
              Export CSV
            </button>
            <button
              type="button"
              onClick={openAdd}
              className="inline-flex items-center gap-2 rounded-lg bg-blue-700 px-4 py-2.5 text-sm font-semibold text-white shadow-sm hover:bg-blue-800"
            >
              <Plus className="h-4 w-4" />
              Add Class
            </button>
          </div>
        </header>

        <div className="flex items-start gap-3 rounded-xl border border-blue-200 bg-blue-50 px-4 py-3.5 text-sm text-blue-900">
          <AlertCircle className="mt-0.5 h-5 w-5 shrink-0" />
          <div>
            <p className="font-semibold">Sample timetable preview</p>
            <p className="mt-0.5 leading-5 text-blue-800">
              The displayed classes and teachers are example data. Changes remain in this page's local state;
              they are not saved to Supabase.
            </p>
          </div>
        </div>

        {message && (
          <div className={`flex items-center justify-between gap-3 rounded-xl border px-4 py-3 text-sm ${
            messageType === 'error'
              ? 'border-rose-200 bg-rose-50 text-rose-800'
              : 'border-emerald-200 bg-emerald-50 text-emerald-800'
          }`}>
            <div className="flex items-center gap-2">
              {messageType === 'error' ? <AlertCircle className="h-4 w-4" /> : <CheckCircle2 className="h-4 w-4" />}
              {message}
            </div>
            <button type="button" onClick={() => setMessage('')} aria-label="Dismiss message">
              <X className="h-4 w-4" />
            </button>
          </div>
        )}

        {/* Stats */}
        <section className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
          {[
            { title: 'Scheduled Classes', value: totalClasses, caption: 'For selected class filters', icon: CalendarDays, style: 'bg-blue-100 text-blue-700', bar: 'bg-blue-500', bg: 'from-blue-50 to-white', border: 'border-blue-100' },
            { title: 'Teachers Assigned', value: uniqueTeachers, caption: 'Unique teachers in this view', icon: Users, style: 'bg-violet-100 text-violet-700', bar: 'bg-violet-500', bg: 'from-violet-50 to-white', border: 'border-violet-100' },
            { title: 'Subjects Covered', value: uniqueSubjects, caption: 'Different subjects scheduled', icon: BookOpen, style: 'bg-emerald-100 text-emerald-700', bar: 'bg-emerald-500', bg: 'from-emerald-50 to-white', border: 'border-emerald-100' },
            { title: 'Busiest Day', value: busiestDay?.day ?? '—', caption: `${busiestDay?.count ?? 0} scheduled classes`, icon: Clock, style: 'bg-amber-100 text-amber-700', bar: 'bg-amber-500', bg: 'from-amber-50 to-white', border: 'border-amber-100' },
          ].map((card) => {
            const Icon = card.icon;
            return (
              <article key={card.title} className={`rounded-2xl border bg-gradient-to-br ${card.bg} ${card.border} p-5 shadow-sm transition hover:-translate-y-0.5 hover:shadow-md`}>
                <div className="flex items-start justify-between">
                  <div className={`flex h-11 w-11 items-center justify-center rounded-xl ${card.style}`}>
                    <Icon className="h-5 w-5" />
                  </div>
                  <span className="rounded-full bg-white/80 px-2.5 py-1 text-[10px] font-semibold text-slate-500">Preview</span>
                </div>
                <p className="mt-4 text-sm font-medium text-slate-500">{card.title}</p>
                <p className="mt-1 truncate text-2xl font-bold text-slate-900">{card.value}</p>
                <p className="mt-1 text-xs text-slate-500">{card.caption}</p>
                <div className="mt-4 h-1.5 overflow-hidden rounded-full bg-slate-200/70">
                  <div className={`h-full rounded-full ${card.bar}`} style={{ width: `${Math.min(100, totalClasses * 7)}%` }} />
                </div>
              </article>
            );
          })}
        </section>

        {/* Filters */}
        <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6">
          <div className="mb-4 flex items-center gap-2">
            <Filter className="h-5 w-5 text-blue-700" />
            <h2 className="font-bold text-slate-900">Class filters</h2>
          </div>
          <div className="grid gap-3 sm:grid-cols-2 xl:grid-cols-5">
            <label className="text-xs font-semibold text-slate-500">
              Semester
              <select value={semesterFilter} onChange={(event) => setSemesterFilter(event.target.value)} className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 bg-white px-3 text-sm font-normal text-slate-700">
                {semesters.map((semester) => <option key={semester}>{semester}</option>)}
              </select>
            </label>
            <label className="text-xs font-semibold text-slate-500">
              Division
              <select value={divisionFilter} onChange={(event) => setDivisionFilter(event.target.value)} className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 bg-white px-3 text-sm font-normal text-slate-700">
                <option>A</option>
                <option>B</option>
                <option>C</option>
              </select>
            </label>
            <label className="text-xs font-semibold text-slate-500">
              Shift
              <select value={shiftFilter} onChange={(event) => setShiftFilter(event.target.value)} className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 bg-white px-3 text-sm font-normal text-slate-700">
                <option>First Shift</option>
                <option>Second Shift</option>
              </select>
            </label>
            <label className="text-xs font-semibold text-slate-500">
              Teacher
              <select value={teacherFilter} onChange={(event) => setTeacherFilter(event.target.value)} className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 bg-white px-3 text-sm font-normal text-slate-700">
                <option>All Teachers</option>
                {teachers.map((teacher) => <option key={teacher}>{teacher}</option>)}
              </select>
            </label>
            <label className="text-xs font-semibold text-slate-500">
              Search schedule
              <div className="relative mt-1.5">
                <Search className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
                <input value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Subject, room..." className="h-11 w-full rounded-lg border border-slate-200 pl-9 pr-3 text-sm font-normal outline-none focus:border-blue-400" />
              </div>
            </label>
          </div>
        </section>

        {/* Week overview */}
        <section className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm">
          <div className="flex flex-col justify-between gap-3 border-b border-slate-100 p-5 sm:flex-row sm:items-center sm:px-6">
            <div>
              <h2 className="text-lg font-bold text-slate-900">Weekly timetable</h2>
              <p className="mt-1 text-sm text-slate-500">{semesterFilter} · Division {divisionFilter} · {shiftFilter}</p>
            </div>
            <div className="flex flex-wrap items-center gap-3 text-xs text-slate-500">
              {subjectColors.map((color, index) => (
                <span key={index} className="inline-flex items-center gap-1.5">
                  <span className={`h-2.5 w-2.5 rounded-full ${color.dot}`} />
                  {['Subject 1', 'Subject 2', 'Subject 3', 'Subject 4', 'Subject 5', 'Subject 6'][index]}
                </span>
              ))}
            </div>
          </div>

          <div className="flex gap-2 overflow-x-auto border-b border-slate-100 px-4 py-3 sm:px-6">
            {weekdays.map((day) => {
              const count = filteredEntries.filter((entry) => entry.day === day).length;
              const active = activeDay === day;
              return (
                <button
                  key={day}
                  type="button"
                  onClick={() => setActiveDay(day)}
                  className={`min-w-[95px] rounded-xl px-4 py-3 text-left transition ${
                    active ? 'bg-blue-700 text-white shadow-md shadow-blue-200' : 'bg-slate-50 text-slate-600 hover:bg-blue-50'
                  }`}
                >
                  <span className="block text-xs font-semibold">{day.slice(0, 3)}</span>
                  <span className={`mt-1 block text-lg font-bold ${active ? 'text-white' : 'text-slate-900'}`}>{count}</span>
                  <span className={`text-[10px] ${active ? 'text-blue-100' : 'text-slate-400'}`}>classes</span>
                </button>
              );
            })}
          </div>

          <div className="p-4 sm:p-6">
            <div className="mb-4 flex items-center justify-between">
              <div>
                <h3 className="text-base font-bold text-slate-900">{activeDay}</h3>
                <p className="mt-1 text-xs text-slate-500">{dayEntries.length} classes scheduled</p>
              </div>
              <div className="flex gap-2">
                <button type="button" onClick={() => setActiveDay(weekdays[Math.max(0, weekdays.indexOf(activeDay) - 1)])} disabled={activeDay === weekdays[0]} aria-label="Previous day" className="rounded-lg border border-slate-200 p-2 text-slate-600 hover:bg-slate-50 disabled:opacity-30">
                  <ChevronLeft className="h-4 w-4" />
                </button>
                <button type="button" onClick={() => setActiveDay(weekdays[Math.min(weekdays.length - 1, weekdays.indexOf(activeDay) + 1)])} disabled={activeDay === weekdays[weekdays.length - 1]} aria-label="Next day" className="rounded-lg border border-slate-200 p-2 text-slate-600 hover:bg-slate-50 disabled:opacity-30">
                  <ChevronRight className="h-4 w-4" />
                </button>
              </div>
            </div>

            <div className="space-y-3">
              {timeSlots.map((slot) => {
                const slotEntries = dayEntries.filter((entry) => entry.start === slot.start);
                return (
                  <div key={slot.start} className="grid gap-3 sm:grid-cols-[125px_1fr]">
                    <div className="flex items-center gap-2 rounded-lg bg-slate-50 px-3 py-3 sm:block">
                      <Clock className="h-4 w-4 text-slate-400 sm:mb-2" />
                      <span className="block text-xs font-bold text-slate-700">{slot.label}</span>
                    </div>

                    <div className="min-h-[65px]">
                      {slotEntries.length ? (
                        <div className="grid gap-2 lg:grid-cols-2">
                          {slotEntries.map((entry) => {
                            const color = colorForSubject(entry.subject);
                            return (
                              <button
                                key={entry.id}
                                type="button"
                                onClick={() => setSelectedEntry(entry)}
                                className={`group rounded-xl border ${color.border} ${color.bg} p-3 text-left transition hover:shadow-md`}
                              >
                                <div className="flex items-start justify-between gap-2">
                                  <div>
                                    <p className={`text-sm font-bold ${color.text}`}>{entry.subject}</p>
                                    <p className="mt-1.5 flex items-center gap-1.5 text-xs text-slate-600">
                                      <UserRound className="h-3.5 w-3.5" />
                                      {entry.teacher}
                                    </p>
                                    <p className="mt-1 flex items-center gap-1.5 text-xs text-slate-600">
                                      <MapPin className="h-3.5 w-3.5" />
                                      {entry.room || 'Room not assigned'}
                                    </p>
                                  </div>
                                  <Pencil className="h-4 w-4 shrink-0 text-slate-500 opacity-0 transition group-hover:opacity-100" />
                                </div>
                                <div className="mt-3 flex flex-wrap gap-1.5">
                                  <span className="rounded-full bg-white/70 px-2 py-1 text-[10px] font-semibold text-slate-600">
                                    {formatTime(entry.start)} – {formatTime(entry.end)}
                                  </span>
                                  <span className="rounded-full bg-white/70 px-2 py-1 text-[10px] font-semibold text-slate-600">
                                    {entry.semester}
                                  </span>
                                </div>
                              </button>
                            );
                          })}
                        </div>
                      ) : (
                        <div className="flex min-h-[65px] items-center rounded-xl border border-dashed border-slate-200 px-4 text-xs text-slate-400">
                          Free slot
                        </div>
                      )}
                    </div>
                  </div>
                );
              })}
            </div>

            {dayEntries.some((entry) => !timeSlots.some((slot) => slot.start === entry.start)) && (
              <div className="mt-4 rounded-xl border border-amber-200 bg-amber-50 p-3 text-xs text-amber-800">
                Some classes use custom start times and are not shown in the standard slot rows below. See the full class list.
              </div>
            )}
          </div>
        </section>

        {/* Teacher workload */}
        <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6">
          <div className="flex items-center gap-3">
            <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-violet-100 text-violet-700">
              <GraduationCap className="h-5 w-5" />
            </div>
            <div>
              <h2 className="font-bold text-slate-900">Teacher workload</h2>
              <p className="mt-1 text-xs text-slate-500">Classes allocated in the currently selected view</p>
            </div>
          </div>

          <div className="mt-5 grid gap-3 sm:grid-cols-2 xl:grid-cols-3">
            {teachers.map((teacher, index) => {
              const count = filteredEntries.filter((entry) => entry.teacher === teacher).length;
              const teacherSubjects = [...new Set(filteredEntries.filter((entry) => entry.teacher === teacher).map((entry) => entry.subject))];

              return (
                <article key={teacher} className="rounded-xl border border-slate-200 p-4">
                  <div className="flex items-center gap-3">
                    <div className={`flex h-10 w-10 items-center justify-center rounded-xl ${subjectColors[index % subjectColors.length].bg} ${subjectColors[index % subjectColors.length].text}`}>
                      <UserRound className="h-5 w-5" />
                    </div>
                    <div className="min-w-0 flex-1">
                      <p className="truncate text-sm font-semibold text-slate-800">{teacher}</p>
                      <p className="mt-0.5 text-xs text-slate-500">{teacherSubjects.length} subject(s)</p>
                    </div>
                    <span className="rounded-lg bg-slate-100 px-2.5 py-1.5 text-xs font-bold text-slate-700">{count} classes</span>
                  </div>
                  <div className="mt-4 h-2 overflow-hidden rounded-full bg-slate-100">
                    <div className={`h-full rounded-full ${subjectColors[index % subjectColors.length].dot}`} style={{ width: `${Math.min(100, (count / Math.max(1, totalClasses)) * 100)}%` }} />
                  </div>
                  <p className="mt-2 truncate text-[11px] text-slate-500">
                    {teacherSubjects.length ? teacherSubjects.join(', ') : 'No classes in current filter'}
                  </p>
                </article>
              );
            })}
          </div>
        </section>

        {/* Complete list */}
        <section className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm">
          <div className="flex flex-col justify-between gap-3 border-b border-slate-100 p-5 sm:flex-row sm:items-center sm:px-6">
            <div>
              <h2 className="text-lg font-bold text-slate-900">All scheduled classes</h2>
              <p className="mt-1 text-sm text-slate-500">Edit or remove individual timetable entries.</p>
            </div>
            <button type="button" onClick={resetPreview} className="inline-flex items-center gap-2 self-start rounded-lg border border-slate-200 px-3 py-2 text-xs font-semibold text-slate-600 hover:bg-slate-50">
              <RotateCcw className="h-4 w-4" />
              Reset Sample Data
            </button>
          </div>

          <div className="overflow-x-auto">
            <table className="w-full min-w-[850px] text-left text-sm">
              <thead className="bg-slate-50 text-xs uppercase tracking-wide text-slate-500">
                <tr>
                  <th className="px-5 py-4 font-semibold">Day & Time</th>
                  <th className="px-4 py-4 font-semibold">Subject</th>
                  <th className="px-4 py-4 font-semibold">Teacher</th>
                  <th className="px-4 py-4 font-semibold">Class</th>
                  <th className="px-4 py-4 font-semibold">Room</th>
                  <th className="px-5 py-4 text-right font-semibold">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {[...filteredEntries]
                  .sort((a, b) => weekdays.indexOf(a.day) - weekdays.indexOf(b.day) || a.start.localeCompare(b.start))
                  .map((entry) => {
                    const color = colorForSubject(entry.subject);
                    return (
                      <tr key={entry.id} className="hover:bg-slate-50/70">
                        <td className="px-5 py-4">
                          <p className="font-semibold text-slate-800">{entry.day}</p>
                          <p className="mt-1 text-xs text-slate-500">{formatTime(entry.start)} – {formatTime(entry.end)}</p>
                        </td>
                        <td className="px-4 py-4">
                          <span className={`inline-flex rounded-lg px-2.5 py-1.5 text-xs font-semibold ${color.bg} ${color.text}`}>{entry.subject}</span>
                        </td>
                        <td className="px-4 py-4 text-slate-600">{entry.teacher}</td>
                        <td className="px-4 py-4 text-slate-600">{entry.semester} · {entry.division} · {entry.shift}</td>
                        <td className="px-4 py-4 text-slate-600">{entry.room || '—'}</td>
                        <td className="px-5 py-4">
                          <div className="flex justify-end gap-1">
                            <button type="button" title="Edit class" onClick={() => openEdit(entry)} className="rounded-lg p-2 text-blue-700 hover:bg-blue-50">
                              <Pencil className="h-4 w-4" />
                            </button>
                            <button type="button" title="Delete class" onClick={() => deleteEntry(entry)} className="rounded-lg p-2 text-rose-600 hover:bg-rose-50">
                              <Trash2 className="h-4 w-4" />
                            </button>
                          </div>
                        </td>
                      </tr>
                    );
                  })}
                {filteredEntries.length === 0 && (
                  <tr>
                    <td colSpan={6} className="px-5 py-12 text-center">
                      <CalendarDays className="mx-auto h-9 w-9 text-slate-300" />
                      <p className="mt-3 font-semibold text-slate-700">No classes found</p>
                      <p className="mt-1 text-sm text-slate-500">Try changing the class filters or add a class.</p>
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        </section>

        <footer className="flex flex-col justify-between gap-2 border-t border-slate-200 py-4 text-xs text-slate-400 sm:flex-row">
          <span>MyGPM · Government Polytechnic Mumbai</span>
          <span>Timetable & Teachers · UI Preview</span>
        </footer>
      </div>

      {/* Add / Edit modal */}
      {modal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/50 p-4">
          <div className="max-h-[92vh] w-full max-w-2xl overflow-y-auto rounded-2xl bg-white p-6 shadow-2xl">
            <div className="flex items-start justify-between gap-3">
              <div>
                <p className="text-sm font-semibold text-blue-700">Timetable editor</p>
                <h2 className="mt-1 text-xl font-bold text-slate-900">{editingId ? 'Edit class' : 'Add a class'}</h2>
                <p className="mt-1 text-sm text-slate-500">Choose the class, time, teacher and room.</p>
              </div>
              <button type="button" onClick={() => setModal(false)} aria-label="Close form" className="rounded-lg p-2 text-slate-500 hover:bg-slate-100">
                <X className="h-5 w-5" />
              </button>
            </div>

            <form onSubmit={saveEntry} className="mt-6 space-y-4">
              <div className="grid gap-4 sm:grid-cols-2">
                <label className="text-sm font-medium text-slate-700">
                  Day
                  <select value={form.day} onChange={(event) => setForm({ ...form, day: event.target.value })} className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 bg-white px-3">
                    {weekdays.map((day) => <option key={day}>{day}</option>)}
                  </select>
                </label>
                <label className="text-sm font-medium text-slate-700">
                  Subject
                  <select value={form.subject} onChange={(event) => setForm({ ...form, subject: event.target.value })} className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 bg-white px-3">
                    {subjects.map((subject) => <option key={subject}>{subject}</option>)}
                  </select>
                </label>
                <label className="text-sm font-medium text-slate-700">
                  Start time
                  <input required type="time" value={form.start} onChange={(event) => setForm({ ...form, start: event.target.value })} className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 px-3" />
                </label>
                <label className="text-sm font-medium text-slate-700">
                  End time
                  <input required type="time" value={form.end} onChange={(event) => setForm({ ...form, end: event.target.value })} className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 px-3" />
                </label>
                <label className="text-sm font-medium text-slate-700">
                  Teacher
                  <select value={form.teacher} onChange={(event) => setForm({ ...form, teacher: event.target.value })} className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 bg-white px-3">
                    {teachers.map((teacher) => <option key={teacher}>{teacher}</option>)}
                  </select>
                </label>
                <label className="text-sm font-medium text-slate-700">
                  Room / Lab
                  <input value={form.room} onChange={(event) => setForm({ ...form, room: event.target.value })} placeholder="e.g. Lab 3 or Room 204" className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 px-3" />
                </label>
                <label className="text-sm font-medium text-slate-700">
                  Semester
                  <select value={form.semester} onChange={(event) => setForm({ ...form, semester: event.target.value })} className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 bg-white px-3">
                    {semesters.map((semester) => <option key={semester}>{semester}</option>)}
                  </select>
                </label>
                <label className="text-sm font-medium text-slate-700">
                  Division
                  <select value={form.division} onChange={(event) => setForm({ ...form, division: event.target.value })} className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 bg-white px-3">
                    <option>A</option>
                    <option>B</option>
                    <option>C</option>
                  </select>
                </label>
                <label className="text-sm font-medium text-slate-700 sm:col-span-2">
                  Shift
                  <select value={form.shift} onChange={(event) => setForm({ ...form, shift: event.target.value })} className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 bg-white px-3">
                    <option>First Shift</option>
                    <option>Second Shift</option>
                  </select>
                </label>
              </div>

              <div className="rounded-xl border border-blue-200 bg-blue-50 p-3 text-xs leading-5 text-blue-800">
                The form checks for overlapping classes in the same semester, division and shift. Teacher conflicts trigger a confirmation.
              </div>

              <div className="flex justify-end gap-2 border-t border-slate-100 pt-4">
                <button type="button" onClick={() => setModal(false)} className="rounded-lg border border-slate-200 px-4 py-2.5 text-sm font-semibold text-slate-600 hover:bg-slate-50">Cancel</button>
                <button type="submit" className="inline-flex items-center gap-2 rounded-lg bg-blue-700 px-4 py-2.5 text-sm font-semibold text-white hover:bg-blue-800">
                  <CheckCircle2 className="h-4 w-4" />
                  {editingId ? 'Save Changes' : 'Add to Timetable'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Class detail modal */}
      {selectedEntry && !modal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/40 p-4">
          <div className="w-full max-w-md rounded-2xl bg-white p-6 shadow-2xl">
            <div className="flex items-start justify-between gap-3">
              <div>
                <p className="text-sm font-semibold text-blue-700">{selectedEntry.day} · {formatTime(selectedEntry.start)}</p>
                <h2 className="mt-1 text-xl font-bold text-slate-900">{selectedEntry.subject}</h2>
              </div>
              <button type="button" onClick={() => setSelectedEntry(null)} aria-label="Close class details" className="rounded-lg p-2 text-slate-500 hover:bg-slate-100">
                <X className="h-5 w-5" />
              </button>
            </div>
            <div className="mt-5 space-y-3">
              {[
                { label: 'Teacher', value: selectedEntry.teacher, icon: UserRound },
                { label: 'Time', value: `${formatTime(selectedEntry.start)} – ${formatTime(selectedEntry.end)}`, icon: Clock },
                { label: 'Room / Lab', value: selectedEntry.room || 'Not assigned', icon: MapPin },
                { label: 'Class', value: `${selectedEntry.semester}, Division ${selectedEntry.division}`, icon: Layers },
                { label: 'Shift', value: selectedEntry.shift, icon: GraduationCap },
              ].map((item) => {
                const Icon = item.icon;
                return (
                  <div key={item.label} className="flex items-center gap-3 rounded-xl bg-slate-50 p-3">
                    <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-white text-slate-600 shadow-sm">
                      <Icon className="h-4 w-4" />
                    </div>
                    <div>
                      <p className="text-[11px] text-slate-500">{item.label}</p>
                      <p className="mt-0.5 text-sm font-semibold text-slate-800">{item.value}</p>
                    </div>
                  </div>
                );
              })}
            </div>
            <div className="mt-5 flex justify-between gap-2 border-t border-slate-100 pt-4">
              <button type="button" onClick={() => deleteEntry(selectedEntry)} className="inline-flex items-center gap-2 rounded-lg border border-rose-200 px-3 py-2.5 text-sm font-semibold text-rose-700 hover:bg-rose-50">
                <Trash2 className="h-4 w-4" />
                Delete
              </button>
              <button type="button" onClick={() => { const entry = selectedEntry; setSelectedEntry(null); openEdit(entry); }} className="inline-flex items-center gap-2 rounded-lg bg-blue-700 px-4 py-2.5 text-sm font-semibold text-white hover:bg-blue-800">
                <Pencil className="h-4 w-4" />
                Edit Class
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
