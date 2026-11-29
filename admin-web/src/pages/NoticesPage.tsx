
import { useMemo, useState, type FormEvent } from 'react';
import {
  Bell,
  FileText,
  Send,
  Clock,
  Archive,
  Plus,
  Search,
  X,
  Pencil,
  Trash2,
  Eye,
  CalendarDays,
  Users,
  AlertTriangle,
  CheckCircle2,
  Megaphone,
  Pin,
  Paperclip,
  Download,
  RotateCcw,
  Filter,
  GraduationCap,
  ChevronRight,
  FileCheck,
  CircleAlert,
  BookOpen,
} from 'lucide-react';

type NoticeStatus = 'Published' | 'Draft' | 'Archived';
type NoticePriority = 'Urgent' | 'Important' | 'Normal';
type NoticeCategory =
  | 'Academic'
  | 'Examination'
  | 'Events'
  | 'Administrative'
  | 'General';

type Notice = {
  id: string;
  title: string;
  message: string;
  category: NoticeCategory;
  priority: NoticePriority;
  status: NoticeStatus;
  audience: string;
  author: string;
  createdAt: string;
  expiresAt: string;
  pinned: boolean;
  attachment: string;
};

const categories: NoticeCategory[] = [
  'Academic',
  'Examination',
  'Events',
  'Administrative',
  'General',
];

const initialNotices: Notice[] = [
  {
    id: 'NT-001',
    title: 'Unit Test 2 Examination Schedule',
    message:
      'Students are requested to check the examination timetable and report to their assigned classrooms before the scheduled start time. Carry your college identity card.',
    category: 'Examination',
    priority: 'Urgent',
    status: 'Published',
    audience: 'All Students',
    author: 'IT Department',
    createdAt: '2026-10-08',
    expiresAt: '2026-10-20',
    pinned: true,
    attachment: 'Unit-Test-2-Schedule.pdf',
  },
  {
    id: 'NT-002',
    title: 'Semester 5 Notes Submission',
    message:
      'Subject teachers should ensure that the required study material and notes are shared with students before the upcoming assessments.',
    category: 'Academic',
    priority: 'Important',
    status: 'Published',
    audience: 'Semester 5',
    author: 'Academic Coordinator',
    createdAt: '2026-10-07',
    expiresAt: '2026-10-18',
    pinned: true,
    attachment: '',
  },
  {
    id: 'NT-003',
    title: 'Technical Event Registration',
    message:
      'Interested students may register for the upcoming technical activities. Check the official event instructions for eligibility and reporting details.',
    category: 'Events',
    priority: 'Normal',
    status: 'Published',
    audience: 'All Students',
    author: 'Student Activities',
    createdAt: '2026-10-05',
    expiresAt: '2026-10-25',
    pinned: false,
    attachment: 'Event-Guidelines.pdf',
  },
  {
    id: 'NT-004',
    title: 'Class Representative Meeting',
    message:
      'Class representatives should review class-related concerns and prepare a short update for the faculty meeting.',
    category: 'Administrative',
    priority: 'Important',
    status: 'Draft',
    audience: 'Class Representatives',
    author: 'IT Department',
    createdAt: '2026-10-09',
    expiresAt: '2026-10-15',
    pinned: false,
    attachment: '',
  },
  {
    id: 'NT-005',
    title: 'Library Timing Update',
    message:
      'Please refer to the library notice board for updated library access timings and book-return instructions.',
    category: 'General',
    priority: 'Normal',
    status: 'Archived',
    audience: 'All Students',
    author: 'Library Office',
    createdAt: '2026-09-15',
    expiresAt: '2026-09-30',
    pinned: false,
    attachment: '',
  },
];

const emptyForm = {
  title: '',
  message: '',
  category: 'Academic' as NoticeCategory,
  priority: 'Normal' as NoticePriority,
  audience: 'All Students',
  expiresAt: '',
  pinned: false,
  attachment: '',
};

function formatDate(date: string) {
  if (!date) return 'No expiry';
  return new Date(`${date}T00:00:00`).toLocaleDateString('en-IN', {
    day: '2-digit',
    month: 'short',
    year: 'numeric',
  });
}

function categoryStyle(category: NoticeCategory) {
  const styles: Record<NoticeCategory, string> = {
    Academic: 'bg-blue-100 text-blue-800',
    Examination: 'bg-rose-100 text-rose-800',
    Events: 'bg-violet-100 text-violet-800',
    Administrative: 'bg-amber-100 text-amber-800',
    General: 'bg-emerald-100 text-emerald-800',
  };
  return styles[category];
}

function priorityStyle(priority: NoticePriority) {
  const styles: Record<NoticePriority, string> = {
    Urgent: 'bg-rose-100 text-rose-800',
    Important: 'bg-amber-100 text-amber-800',
    Normal: 'bg-slate-100 text-slate-700',
  };
  return styles[priority];
}

function statusStyle(status: NoticeStatus) {
  const styles: Record<NoticeStatus, string> = {
    Published: 'bg-emerald-100 text-emerald-800',
    Draft: 'bg-amber-100 text-amber-800',
    Archived: 'bg-slate-200 text-slate-700',
  };
  return styles[status];
}

export function NoticesPage() {
  const [notices, setNotices] = useState<Notice[]>(initialNotices);
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('All Statuses');
  const [categoryFilter, setCategoryFilter] = useState('All Categories');
  const [priorityFilter, setPriorityFilter] = useState('All Priorities');
  const [audienceFilter, setAudienceFilter] = useState('All Audiences');
  const [activeTab, setActiveTab] = useState('All Notices');
  const [modal, setModal] = useState<'edit' | 'view' | null>(null);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [selectedNotice, setSelectedNotice] = useState<Notice | null>(null);
  const [form, setForm] = useState({ ...emptyForm });
  const [message, setMessage] = useState('');
  const [messageType, setMessageType] = useState<'success' | 'error'>('success');

  const filteredNotices = useMemo(() => {
    const query = search.trim().toLowerCase();

    return notices
      .filter((notice) => {
        const matchesSearch = [
          notice.title,
          notice.message,
          notice.author,
          notice.category,
          notice.audience,
        ].some((value) => value.toLowerCase().includes(query));

        return (
          matchesSearch &&
          (statusFilter === 'All Statuses' || notice.status === statusFilter) &&
          (categoryFilter === 'All Categories' || notice.category === categoryFilter) &&
          (priorityFilter === 'All Priorities' || notice.priority === priorityFilter) &&
          (audienceFilter === 'All Audiences' || notice.audience === audienceFilter) &&
          (
            activeTab === 'All Notices' ||
            (activeTab === 'Published' && notice.status === 'Published') ||
            (activeTab === 'Drafts' && notice.status === 'Draft') ||
            (activeTab === 'Archived' && notice.status === 'Archived')
          )
        );
      })
      .sort((a, b) => {
        if (a.pinned !== b.pinned) return a.pinned ? -1 : 1;
        return b.createdAt.localeCompare(a.createdAt);
      });
  }, [
    notices,
    search,
    statusFilter,
    categoryFilter,
    priorityFilter,
    audienceFilter,
    activeTab,
  ]);

  const publishedCount = notices.filter((notice) => notice.status === 'Published').length;
  const draftCount = notices.filter((notice) => notice.status === 'Draft').length;
  const archivedCount = notices.filter((notice) => notice.status === 'Archived').length;
  const urgentCount = notices.filter(
    (notice) => notice.status === 'Published' && notice.priority === 'Urgent'
  ).length;

  function notify(text: string, type: 'success' | 'error' = 'success') {
    setMessage(text);
    setMessageType(type);
  }

  function openCreate() {
    setEditingId(null);
    setForm({ ...emptyForm });
    setModal('edit');
  }

  function openEdit(notice: Notice) {
    setEditingId(notice.id);
    setForm({
      title: notice.title,
      message: notice.message,
      category: notice.category,
      priority: notice.priority,
      audience: notice.audience,
      expiresAt: notice.expiresAt,
      pinned: notice.pinned,
      attachment: notice.attachment,
    });
    setModal('edit');
  }

  function saveNotice(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();

    if (!form.title.trim() || !form.message.trim()) {
      notify('Enter both a notice title and message.', 'error');
      return;
    }

    if (form.expiresAt && form.expiresAt < new Date().toISOString().slice(0, 10)) {
  // Handle expired date
}

    const today = new Date().toISOString().slice(0, 10);

    if (form.expiresAt && form.expiresAt < today) {
      notify('Expiry date cannot be in the past.', 'error');
      return;
    }

    if (editingId) {
      setNotices((current) =>
        current.map((notice) =>
          notice.id === editingId
            ? {
                ...notice,
                ...form,
                title: form.title.trim(),
                message: form.message.trim(),
              }
            : notice
        )
      );
      notify('Notice updated in the local preview.');
    } else {
      const newNotice: Notice = {
        ...form,
        id: `NT-${Date.now().toString().slice(-6)}`,
        title: form.title.trim(),
        message: form.message.trim(),
        status: 'Draft',
        author: 'Teacher Admin',
        createdAt: today,
      };

      setNotices((current) => [newNotice, ...current]);
      notify('Notice saved as a draft. Publish it when ready.');
    }

    setModal(null);
    setEditingId(null);
  }

  function publishNotice(notice: Notice) {
    setNotices((current) =>
      current.map((item) =>
        item.id === notice.id ? { ...item, status: 'Published' } : item
      )
    );
    notify(`"${notice.title}" marked as published in the local preview.`);
  }

  function archiveNotice(notice: Notice) {
    setNotices((current) =>
      current.map((item) =>
        item.id === notice.id ? { ...item, status: 'Archived', pinned: false } : item
      )
    );
    if (selectedNotice?.id === notice.id) setSelectedNotice(null);
    notify(`"${notice.title}" archived in the local preview.`);
  }

  function deleteNotice(notice: Notice) {
    if (!window.confirm(`Permanently delete "${notice.title}" from this preview?`)) return;

    setNotices((current) => current.filter((item) => item.id !== notice.id));
    if (selectedNotice?.id === notice.id) {
      setSelectedNotice(null);
      setModal(null);
    }
    notify('Notice deleted from the local preview.');
  }

  function togglePin(notice: Notice) {
    setNotices((current) =>
      current.map((item) =>
        item.id === notice.id ? { ...item, pinned: !item.pinned } : item
      )
    );
    notify(notice.pinned ? 'Notice unpinned.' : 'Notice pinned to the top.');
  }

  function resetPreview() {
    if (!window.confirm('Reset notices to the original sample data?')) return;
    setNotices(initialNotices);
    setSearch('');
    setStatusFilter('All Statuses');
    setCategoryFilter('All Categories');
    setPriorityFilter('All Priorities');
    setAudienceFilter('All Audiences');
    setActiveTab('All Notices');
    setModal(null);
    setSelectedNotice(null);
    notify('Notices preview reset.');
  }

  function exportCSV() {
    const rows = [
      [
        'ID',
        'Title',
        'Message',
        'Category',
        'Priority',
        'Status',
        'Audience',
        'Author',
        'Created',
        'Expires',
        'Pinned',
        'Attachment',
      ],
      ...filteredNotices.map((notice) => [
        notice.id,
        notice.title,
        notice.message,
        notice.category,
        notice.priority,
        notice.status,
        notice.audience,
        notice.author,
        notice.createdAt,
        notice.expiresAt,
        notice.pinned ? 'Yes' : 'No',
        notice.attachment,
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
    link.download = 'mygpm-notices-preview.csv';
    link.click();
    URL.revokeObjectURL(url);
    notify('Filtered notices exported as CSV.');
  }

  function openDetails(notice: Notice) {
    setSelectedNotice(notice);
    setModal('view');
  }

  function closeModal() {
    setModal(null);
    setSelectedNotice(null);
  }

  return (
    <div className="min-h-screen bg-[#f5f7fc] px-4 py-6 sm:px-6 lg:px-8">
      <div className="mx-auto max-w-[1500px] space-y-6">

        {/* Header */}
        <header className="flex flex-col justify-between gap-4 lg:flex-row lg:items-end">
          <div>
            <p className="text-sm font-semibold text-violet-700">Academic Operations</p>
            <h1 className="mt-1 text-3xl font-bold tracking-tight text-slate-900">
              Notices & Circulars
            </h1>
            <p className="mt-2 max-w-2xl text-sm leading-6 text-slate-500">
              Create announcements, share academic updates, manage circulars and target the right audience.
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
              onClick={openCreate}
              className="inline-flex items-center gap-2 rounded-lg bg-violet-700 px-4 py-2.5 text-sm font-semibold text-white shadow-sm hover:bg-violet-800"
            >
              <Plus className="h-4 w-4" />
              Create Notice
            </button>
          </div>
        </header>

        <div className="flex items-start gap-3 rounded-xl border border-violet-200 bg-violet-50 px-4 py-3.5 text-sm text-violet-900">
          <AlertTriangle className="mt-0.5 h-5 w-5 shrink-0" />
          <div>
            <p className="font-semibold">Frontend preview only</p>
            <p className="mt-0.5 leading-5 text-violet-800">
              Sample notices are shown for demonstration. Creating, publishing, editing and deleting notices
              changes local page state only; nothing is sent to Supabase or to students.
            </p>
          </div>
        </div>

        {message && (
          <div
            role="status"
            className={`flex items-center justify-between gap-3 rounded-xl border px-4 py-3 text-sm ${
              messageType === 'error'
                ? 'border-rose-200 bg-rose-50 text-rose-800'
                : 'border-emerald-200 bg-emerald-50 text-emerald-800'
            }`}
          >
            <div className="flex items-center gap-2">
              {messageType === 'error' ? (
                <CircleAlert className="h-4 w-4" />
              ) : (
                <CheckCircle2 className="h-4 w-4" />
              )}
              {message}
            </div>
            <button type="button" onClick={() => setMessage('')} aria-label="Dismiss message">
              <X className="h-4 w-4" />
            </button>
          </div>
        )}

        {/* Analytics cards */}
        <section className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
          {[
            {
              title: 'Published Notices',
              value: publishedCount,
              caption: 'Currently published in preview',
              icon: Send,
              bg: 'from-emerald-50 to-white',
              border: 'border-emerald-100',
              iconStyle: 'bg-emerald-100 text-emerald-700',
              bar: 'bg-emerald-500',
            },
            {
              title: 'Drafts',
              value: draftCount,
              caption: 'Waiting to be published',
              icon: FileText,
              bg: 'from-amber-50 to-white',
              border: 'border-amber-100',
              iconStyle: 'bg-amber-100 text-amber-700',
              bar: 'bg-amber-500',
            },
            {
              title: 'Urgent Notices',
              value: urgentCount,
              caption: 'Published and marked urgent',
              icon: AlertTriangle,
              bg: 'from-rose-50 to-white',
              border: 'border-rose-100',
              iconStyle: 'bg-rose-100 text-rose-700',
              bar: 'bg-rose-500',
            },
            {
              title: 'Archived',
              value: archivedCount,
              caption: 'Older notices kept for reference',
              icon: Archive,
              bg: 'from-blue-50 to-white',
              border: 'border-blue-100',
              iconStyle: 'bg-blue-100 text-blue-700',
              bar: 'bg-blue-500',
            },
          ].map((card) => {
            const Icon = card.icon;
            const total = notices.length || 1;
            return (
              <article
                key={card.title}
                className={`rounded-2xl border bg-gradient-to-br ${card.bg} ${card.border} p-5 shadow-sm transition hover:-translate-y-0.5 hover:shadow-md`}
              >
                <div className="flex items-start justify-between gap-3">
                  <div className={`flex h-11 w-11 items-center justify-center rounded-xl ${card.iconStyle}`}>
                    <Icon className="h-5 w-5" />
                  </div>
                  <span className="rounded-full bg-white/80 px-2.5 py-1 text-[10px] font-semibold text-slate-500">
                    Preview
                  </span>
                </div>
                <p className="mt-4 text-sm font-medium text-slate-500">{card.title}</p>
                <p className="mt-1 text-3xl font-bold text-slate-900">{card.value}</p>
                <p className="mt-1 text-xs text-slate-500">{card.caption}</p>
                <div className="mt-4 h-1.5 overflow-hidden rounded-full bg-slate-200/70">
                  <div
                    className={`h-full rounded-full ${card.bar}`}
                    style={{ width: `${Math.min(100, (card.value / total) * 100)}%` }}
                  />
                </div>
              </article>
            );
          })}
        </section>

        {/* Publishing workflow */}
        <section className="grid gap-5 xl:grid-cols-5">
          <article className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6 xl:col-span-3">
            <div className="flex items-center gap-3">
              <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-indigo-100 text-indigo-700">
                <Megaphone className="h-5 w-5" />
              </div>
              <div>
                <h2 className="font-bold text-slate-900">Publishing workflow</h2>
                <p className="mt-1 text-xs text-slate-500">Track notices through their lifecycle</p>
              </div>
            </div>

            <div className="mt-6 grid gap-3 sm:grid-cols-3">
              {[
                {
                  label: 'Draft',
                  count: draftCount,
                  description: 'Prepare and review',
                  icon: FileText,
                  style: 'border-amber-200 bg-amber-50 text-amber-800',
                },
                {
                  label: 'Published',
                  count: publishedCount,
                  description: 'Ready for audience',
                  icon: Send,
                  style: 'border-emerald-200 bg-emerald-50 text-emerald-800',
                },
                {
                  label: 'Archived',
                  count: archivedCount,
                  description: 'Saved for reference',
                  icon: Archive,
                  style: 'border-slate-200 bg-slate-50 text-slate-700',
                },
              ].map((step) => {
                const Icon = step.icon;
                return (
                  <button
                    key={step.label}
                    type="button"
                    onClick={() => {
                      setActiveTab(step.label === 'Draft' ? 'Drafts' : step.label === 'Published' ? 'Published' : 'Archived');
                      setStatusFilter('All Statuses');
                    }}
                    className={`rounded-xl border p-4 text-left transition hover:-translate-y-0.5 hover:shadow-sm ${step.style}`}
                  >
                    <div className="flex items-center justify-between">
                      <Icon className="h-5 w-5" />
                      <span className="text-2xl font-bold">{step.count}</span>
                    </div>
                    <p className="mt-4 text-sm font-bold">{step.label}</p>
                    <p className="mt-1 text-xs opacity-75">{step.description}</p>
                  </button>
                );
              })}
            </div>

            <div className="mt-5 rounded-xl bg-indigo-50 p-4">
              <div className="flex items-start gap-3">
                <GraduationCap className="mt-0.5 h-5 w-5 shrink-0 text-indigo-700" />
                <div>
                  <p className="text-sm font-semibold text-indigo-900">Teacher review and approval</p>
                  <p className="mt-1 text-xs leading-5 text-indigo-800">
                    Drafts can be reviewed before publication. In the real app, publishing should require
                    the appropriate teacher permission and record who approved the notice.
                  </p>
                </div>
              </div>
            </div>
          </article>

          <article className="overflow-hidden rounded-2xl bg-gradient-to-br from-[#4c1d95] via-[#6d28d9] to-[#a855f7] p-6 text-white shadow-lg shadow-violet-200/50 xl:col-span-2">
            <div className="flex items-center gap-3">
              <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-white/15">
                <Users className="h-5 w-5" />
              </div>
              <div>
                <h2 className="font-bold">Audience targeting</h2>
                <p className="mt-1 text-xs text-violet-100">Select who should receive each notice</p>
              </div>
            </div>

            <div className="mt-5 space-y-3">
              {[
                { label: 'All Students', description: 'College-wide announcements', icon: Users },
                { label: 'Semester 5', description: 'Semester-specific information', icon: BookOpen },
                { label: 'Class Representatives', description: 'CR instructions and coordination', icon: GraduationCap },
                { label: 'Teachers', description: 'Faculty-only communication', icon: FileCheck },
              ].map((item) => {
                const Icon = item.icon;
                const count = notices.filter(
                  (notice) => notice.audience === item.label && notice.status === 'Published'
                ).length;
                return (
                  <button
                    key={item.label}
                    type="button"
                    onClick={() => {
                      setAudienceFilter(item.label);
                      setActiveTab('All Notices');
                    }}
                    className="flex w-full items-center gap-3 rounded-xl border border-white/15 bg-white/10 p-3 text-left transition hover:bg-white/20"
                  >
                    <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg bg-white/15">
                      <Icon className="h-4 w-4" />
                    </div>
                    <div className="min-w-0 flex-1">
                      <p className="text-sm font-semibold">{item.label}</p>
                      <p className="mt-0.5 text-[11px] text-violet-100">{item.description}</p>
                    </div>
                    <span className="rounded-full bg-white/15 px-2 py-1 text-xs font-bold">{count}</span>
                  </button>
                );
              })}
            </div>
            <p className="mt-4 text-xs leading-5 text-violet-100">
              Audience selection is a preview filter, not a real notification or delivery mechanism.
            </p>
          </article>
        </section>

        {/* Notice list */}
        <section className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm">
          <div className="border-b border-slate-100 p-5 sm:p-6">
            <div className="flex flex-col justify-between gap-4 lg:flex-row lg:items-center">
              <div>
                <h2 className="text-lg font-bold text-slate-900">Notice board</h2>
                <p className="mt-1 text-sm text-slate-500">
                  Manage circulars, academic updates and announcements.
                </p>
              </div>
              <button
                type="button"
                onClick={resetPreview}
                className="inline-flex items-center gap-2 self-start rounded-lg border border-slate-200 px-3 py-2 text-xs font-semibold text-slate-600 hover:bg-slate-50"
              >
                <RotateCcw className="h-4 w-4" />
                Reset Preview
              </button>
            </div>

            <div className="mt-5 flex flex-wrap gap-2">
              {['All Notices', 'Published', 'Drafts', 'Archived'].map((tab) => (
                <button
                  key={tab}
                  type="button"
                  onClick={() => {
                    setActiveTab(tab);
                    setStatusFilter('All Statuses');
                  }}
                  className={`rounded-full px-4 py-2 text-xs font-semibold transition ${
                    activeTab === tab
                      ? 'bg-violet-700 text-white shadow-sm'
                      : 'bg-slate-100 text-slate-600 hover:bg-slate-200'
                  }`}
                >
                  {tab}
                  <span className={`ml-2 rounded-full px-1.5 py-0.5 text-[10px] ${
                    activeTab === tab ? 'bg-white/20' : 'bg-white'
                  }`}>
                    {tab === 'All Notices'
                      ? notices.length
                      : tab === 'Published'
                        ? publishedCount
                        : tab === 'Drafts'
                          ? draftCount
                          : archivedCount}
                  </span>
                </button>
              ))}
            </div>

            <div className="mt-4 grid gap-3 sm:grid-cols-2 xl:grid-cols-5">
              <div className="relative sm:col-span-2 xl:col-span-1">
                <Search className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
                <input
                  value={search}
                  onChange={(event) => setSearch(event.target.value)}
                  placeholder="Search notices..."
                  className="h-11 w-full rounded-lg border border-slate-200 pl-9 pr-3 text-sm outline-none focus:border-violet-400"
                />
              </div>

              <label className="text-xs font-semibold text-slate-500">
                Status
                <select value={statusFilter} onChange={(event) => setStatusFilter(event.target.value)} className="mt-1 h-11 w-full rounded-lg border border-slate-200 bg-white px-3 text-sm font-normal text-slate-700">
                  <option>All Statuses</option>
                  <option>Published</option>
                  <option>Draft</option>
                  <option>Archived</option>
                </select>
              </label>

              <label className="text-xs font-semibold text-slate-500">
                Category
                <select value={categoryFilter} onChange={(event) => setCategoryFilter(event.target.value)} className="mt-1 h-11 w-full rounded-lg border border-slate-200 bg-white px-3 text-sm font-normal text-slate-700">
                  <option>All Categories</option>
                  {categories.map((category) => <option key={category}>{category}</option>)}
                </select>
              </label>

              <label className="text-xs font-semibold text-slate-500">
                Priority
                <select value={priorityFilter} onChange={(event) => setPriorityFilter(event.target.value)} className="mt-1 h-11 w-full rounded-lg border border-slate-200 bg-white px-3 text-sm font-normal text-slate-700">
                  <option>All Priorities</option>
                  <option>Urgent</option>
                  <option>Important</option>
                  <option>Normal</option>
                </select>
              </label>

              <label className="text-xs font-semibold text-slate-500">
                Audience
                <select value={audienceFilter} onChange={(event) => setAudienceFilter(event.target.value)} className="mt-1 h-11 w-full rounded-lg border border-slate-200 bg-white px-3 text-sm font-normal text-slate-700">
                  <option>All Audiences</option>
                  <option>All Students</option>
                  <option>Semester 5</option>
                  <option>Class Representatives</option>
                  <option>Teachers</option>
                </select>
              </label>
            </div>
          </div>

          <div className="space-y-4 p-4 sm:p-6">
            {filteredNotices.map((notice) => (
              <article
                key={notice.id}
                className={`rounded-2xl border p-4 transition hover:shadow-sm sm:p-5 ${
                  notice.priority === 'Urgent'
                    ? 'border-rose-200 bg-gradient-to-r from-rose-50/70 to-white'
                    : notice.pinned
                      ? 'border-violet-200 bg-gradient-to-r from-violet-50/60 to-white'
                      : 'border-slate-200 bg-white'
                }`}
              >
                <div className="flex flex-col gap-4 xl:flex-row xl:items-start">
                  <div className={`flex h-12 w-12 shrink-0 items-center justify-center rounded-xl ${
                    notice.category === 'Examination'
                      ? 'bg-rose-100 text-rose-700'
                      : notice.category === 'Academic'
                        ? 'bg-blue-100 text-blue-700'
                        : notice.category === 'Events'
                          ? 'bg-violet-100 text-violet-700'
                          : notice.category === 'Administrative'
                            ? 'bg-amber-100 text-amber-700'
                            : 'bg-emerald-100 text-emerald-700'
                  }`}>
                    {notice.category === 'Examination' ? (
                      <FileCheck className="h-6 w-6" />
                    ) : notice.category === 'Academic' ? (
                      <BookOpen className="h-6 w-6" />
                    ) : notice.category === 'Events' ? (
                      <CalendarDays className="h-6 w-6" />
                    ) : (
                      <FileText className="h-6 w-6" />
                    )}
                  </div>

                  <div className="min-w-0 flex-1">
                    <div className="flex flex-wrap items-center gap-2">
                      {notice.pinned && (
                        <span className="inline-flex items-center gap-1 rounded-full bg-violet-100 px-2 py-1 text-[10px] font-bold text-violet-800">
                          <Pin className="h-3 w-3" />
                          PINNED
                        </span>
                      )}
                      <span className={`rounded-full px-2.5 py-1 text-[10px] font-semibold ${categoryStyle(notice.category)}`}>
                        {notice.category}
                      </span>
                      <span className={`rounded-full px-2.5 py-1 text-[10px] font-semibold ${priorityStyle(notice.priority)}`}>
                        {notice.priority}
                      </span>
                      <span className={`rounded-full px-2.5 py-1 text-[10px] font-semibold ${statusStyle(notice.status)}`}>
                        {notice.status}
                      </span>
                    </div>

                    <button
                      type="button"
                      onClick={() => openDetails(notice)}
                      className="mt-3 text-left text-base font-bold text-slate-900 hover:text-violet-700"
                    >
                      {notice.title}
                    </button>

                    <p className="mt-2 line-clamp-2 max-w-4xl text-sm leading-6 text-slate-600">
                      {notice.message}
                    </p>

                    <div className="mt-4 flex flex-wrap gap-x-5 gap-y-2 text-xs text-slate-500">
                      <span className="inline-flex items-center gap-1.5">
                        <Users className="h-3.5 w-3.5" />
                        {notice.audience}
                      </span>
                      <span className="inline-flex items-center gap-1.5">
                        <Clock className="h-3.5 w-3.5" />
                        Created {formatDate(notice.createdAt)}
                      </span>
                      <span className="inline-flex items-center gap-1.5">
                        <CalendarDays className="h-3.5 w-3.5" />
                        Expires {formatDate(notice.expiresAt)}
                      </span>
                      {notice.attachment && (
                        <span className="inline-flex items-center gap-1.5 text-blue-700">
                          <Paperclip className="h-3.5 w-3.5" />
                          {notice.attachment}
                        </span>
                      )}
                    </div>
                    <p className="mt-2 text-[11px] text-slate-400">Posted by {notice.author} · {notice.id}</p>
                  </div>

                  <div className="flex flex-wrap gap-1 xl:justify-end">
                    <button
                      type="button"
                      title="View notice"
                      onClick={() => openDetails(notice)}
                      className="rounded-lg p-2 text-slate-500 hover:bg-blue-50 hover:text-blue-700"
                    >
                      <Eye className="h-4 w-4" />
                    </button>
                    <button
                      type="button"
                      title="Edit notice"
                      onClick={() => openEdit(notice)}
                      className="rounded-lg p-2 text-slate-500 hover:bg-violet-50 hover:text-violet-700"
                    >
                      <Pencil className="h-4 w-4" />
                    </button>
                    <button
                      type="button"
                      title={notice.pinned ? 'Unpin notice' : 'Pin notice'}
                      onClick={() => togglePin(notice)}
                      className={`rounded-lg p-2 ${notice.pinned ? 'bg-violet-100 text-violet-700' : 'text-slate-500 hover:bg-violet-50 hover:text-violet-700'}`}
                    >
                      <Pin className="h-4 w-4" />
                    </button>

                    {notice.status !== 'Published' && (
                      <button
                        type="button"
                        title="Publish notice"
                        onClick={() => publishNotice(notice)}
                        className="rounded-lg p-2 text-emerald-700 hover:bg-emerald-50"
                      >
                        <Send className="h-4 w-4" />
                      </button>
                    )}

                    {notice.status !== 'Archived' && (
                      <button
                        type="button"
                        title="Archive notice"
                        onClick={() => archiveNotice(notice)}
                        className="rounded-lg p-2 text-amber-700 hover:bg-amber-50"
                      >
                        <Archive className="h-4 w-4" />
                      </button>
                    )}

                    <button
                      type="button"
                      title="Delete notice"
                      onClick={() => deleteNotice(notice)}
                      className="rounded-lg p-2 text-rose-600 hover:bg-rose-50"
                    >
                      <Trash2 className="h-4 w-4" />
                    </button>
                  </div>
                </div>
              </article>
            ))}

            {filteredNotices.length === 0 && (
              <div className="rounded-2xl border border-dashed border-slate-200 py-14 text-center">
                <Search className="mx-auto h-9 w-9 text-slate-300" />
                <p className="mt-3 font-semibold text-slate-700">No notices found</p>
                <p className="mt-1 text-sm text-slate-500">Try another search or change the filters.</p>
                <button
                  type="button"
                  onClick={() => {
                    setSearch('');
                    setStatusFilter('All Statuses');
                    setCategoryFilter('All Categories');
                    setPriorityFilter('All Priorities');
                    setAudienceFilter('All Audiences');
                    setActiveTab('All Notices');
                  }}
                  className="mt-3 text-sm font-semibold text-violet-700 hover:underline"
                >
                  Clear filters
                </button>
              </div>
            )}
          </div>

          <div className="flex flex-col justify-between gap-2 border-t border-slate-100 bg-slate-50/70 px-5 py-4 text-xs text-slate-500 sm:flex-row sm:items-center">
            <span>Notices & Circulars · Local preview</span>
            <span>{filteredNotices.length} notice(s) displayed</span>
          </div>
        </section>

        <footer className="flex flex-col justify-between gap-2 border-t border-slate-200 py-4 text-xs text-slate-400 sm:flex-row">
          <span>MyGPM · Government Polytechnic Mumbai</span>
          <span>Notices & Circulars · UI Preview</span>
        </footer>
      </div>

      {/* Create / Edit notice */}
      {modal === 'edit' && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/50 p-4">
          <div className="max-h-[94vh] w-full max-w-2xl overflow-y-auto rounded-2xl bg-white p-6 shadow-2xl">
            <div className="flex items-start justify-between gap-3">
              <div>
                <p className="text-sm font-semibold text-violet-700">Notice composer</p>
                <h2 className="mt-1 text-xl font-bold text-slate-900">
                  {editingId ? 'Edit notice' : 'Create a notice'}
                </h2>
                <p className="mt-1 text-sm text-slate-500">
                  New notices are saved as drafts in this preview.
                </p>
              </div>
              <button type="button" onClick={closeModal} aria-label="Close notice form" className="rounded-lg p-2 text-slate-500 hover:bg-slate-100">
                <X className="h-5 w-5" />
              </button>
            </div>

            <form onSubmit={saveNotice} className="mt-6 space-y-4">
              <label className="block text-sm font-medium text-slate-700">
                Notice title *
                <input
                  required
                  maxLength={140}
                  value={form.title}
                  onChange={(event) => setForm({ ...form, title: event.target.value })}
                  placeholder="Enter a clear notice title"
                  className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 px-3 text-sm outline-none focus:border-violet-400"
                />
              </label>

              <label className="block text-sm font-medium text-slate-700">
                Notice message *
                <textarea
                  required
                  rows={5}
                  maxLength={3000}
                  value={form.message}
                  onChange={(event) => setForm({ ...form, message: event.target.value })}
                  placeholder="Write the full announcement or circular..."
                  className="mt-1.5 w-full resize-y rounded-lg border border-slate-200 p-3 text-sm leading-6 outline-none focus:border-violet-400"
                />
                <span className="mt-1 block text-right text-[10px] text-slate-400">
                  {form.message.length}/3000 characters
                </span>
              </label>

              <div className="grid gap-4 sm:grid-cols-2">
                <label className="text-sm font-medium text-slate-700">
                  Category
                  <select
                    value={form.category}
                    onChange={(event) => setForm({ ...form, category: event.target.value as NoticeCategory })}
                    className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 bg-white px-3"
                  >
                    {categories.map((category) => <option key={category}>{category}</option>)}
                  </select>
                </label>

                <label className="text-sm font-medium text-slate-700">
                  Priority
                  <select
                    value={form.priority}
                    onChange={(event) => setForm({ ...form, priority: event.target.value as NoticePriority })}
                    className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 bg-white px-3"
                  >
                    <option>Normal</option>
                    <option>Important</option>
                    <option>Urgent</option>
                  </select>
                </label>

                <label className="text-sm font-medium text-slate-700">
                  Target audience
                  <select
                    value={form.audience}
                    onChange={(event) => setForm({ ...form, audience: event.target.value })}
                    className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 bg-white px-3"
                  >
                    <option>All Students</option>
                    <option>Semester 1</option>
                    <option>Semester 2</option>
                    <option>Semester 3</option>
                    <option>Semester 4</option>
                    <option>Semester 5</option>
                    <option>Semester 6</option>
                    <option>Class Representatives</option>
                    <option>Teachers</option>
                  </select>
                </label>

                <label className="text-sm font-medium text-slate-700">
                  Expiry date
                  <input
                    type="date"
                    min={new Date().toISOString().slice(0, 10)}
                    value={form.expiresAt}
                    onChange={(event) => setForm({ ...form, expiresAt: event.target.value })}
                    className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 px-3"
                  />
                </label>

                <label className="text-sm font-medium text-slate-700 sm:col-span-2">
                  Attachment filename (optional)
                  <input
                    value={form.attachment}
                    onChange={(event) => setForm({ ...form, attachment: event.target.value })}
                    placeholder="e.g. Examination-Schedule.pdf"
                    className="mt-1.5 h-11 w-full rounded-lg border border-slate-200 px-3 text-sm"
                  />
                  <span className="mt-1 block text-xs text-slate-400">
                    This is a filename label only. Actual file uploads need storage integration.
                  </span>
                </label>
              </div>

              <label className="flex cursor-pointer items-start gap-3 rounded-xl border border-violet-200 bg-violet-50 p-4">
                <input
                  type="checkbox"
                  checked={form.pinned}
                  onChange={(event) => setForm({ ...form, pinned: event.target.checked })}
                  className="mt-1 h-4 w-4 accent-violet-700"
                />
                <span>
                  <span className="block text-sm font-semibold text-violet-900">Pin this notice</span>
                  <span className="mt-1 block text-xs leading-5 text-violet-800">
                    Keep this notice at the top of the notice board.
                  </span>
                </span>
              </label>

              <div className="flex justify-end gap-2 border-t border-slate-100 pt-4">
                <button type="button" onClick={closeModal} className="rounded-lg border border-slate-200 px-4 py-2.5 text-sm font-semibold text-slate-600 hover:bg-slate-50">
                  Cancel
                </button>
                <button type="submit" className="inline-flex items-center gap-2 rounded-lg bg-violet-700 px-4 py-2.5 text-sm font-semibold text-white hover:bg-violet-800">
                  <FileText className="h-4 w-4" />
                  {editingId ? 'Save Changes' : 'Save as Draft'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Notice details */}
      {modal === 'view' && selectedNotice && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/50 p-4">
          <div className="max-h-[90vh] w-full max-w-2xl overflow-y-auto rounded-2xl bg-white p-6 shadow-2xl">
            <div className="flex items-start justify-between gap-3">
              <div>
                <div className="flex flex-wrap gap-2">
                  <span className={`rounded-full px-2.5 py-1 text-[10px] font-semibold ${categoryStyle(selectedNotice.category)}`}>
                    {selectedNotice.category}
                  </span>
                  <span className={`rounded-full px-2.5 py-1 text-[10px] font-semibold ${priorityStyle(selectedNotice.priority)}`}>
                    {selectedNotice.priority}
                  </span>
                  <span className={`rounded-full px-2.5 py-1 text-[10px] font-semibold ${statusStyle(selectedNotice.status)}`}>
                    {selectedNotice.status}
                  </span>
                </div>
                <h2 className="mt-4 text-2xl font-bold text-slate-900">{selectedNotice.title}</h2>
                <p className="mt-2 text-xs text-slate-500">
                  {selectedNotice.id} · Posted by {selectedNotice.author}
                </p>
              </div>
              <button type="button" onClick={closeModal} aria-label="Close notice details" className="rounded-lg p-2 text-slate-500 hover:bg-slate-100">
                <X className="h-5 w-5" />
              </button>
            </div>

            <div className="mt-6 whitespace-pre-wrap rounded-xl bg-slate-50 p-5 text-sm leading-7 text-slate-700">
              {selectedNotice.message}
            </div>

            <div className="mt-4 grid gap-3 sm:grid-cols-2">
              {[
                { label: 'Target audience', value: selectedNotice.audience, icon: Users },
                { label: 'Created on', value: formatDate(selectedNotice.createdAt), icon: CalendarDays },
                { label: 'Expiry date', value: formatDate(selectedNotice.expiresAt), icon: Clock },
                { label: 'Attachment', value: selectedNotice.attachment || 'No attachment', icon: Paperclip },
              ].map((item) => {
                const Icon = item.icon;
                return (
                  <div key={item.label} className="flex items-center gap-3 rounded-xl border border-slate-200 p-3">
                    <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-violet-50 text-violet-700">
                      <Icon className="h-4 w-4" />
                    </div>
                    <div className="min-w-0">
                      <p className="text-[11px] text-slate-500">{item.label}</p>
                      <p className="mt-0.5 break-words text-sm font-semibold text-slate-800">{item.value}</p>
                    </div>
                  </div>
                );
              })}
            </div>

            <div className="mt-6 flex flex-wrap justify-between gap-2 border-t border-slate-100 pt-4">
              <button type="button" onClick={() => deleteNotice(selectedNotice)} className="inline-flex items-center gap-2 rounded-lg border border-rose-200 px-3 py-2.5 text-sm font-semibold text-rose-700 hover:bg-rose-50">
                <Trash2 className="h-4 w-4" />
                Delete
              </button>
              <div className="flex flex-wrap gap-2">
                {selectedNotice.status !== 'Published' && (
                  <button
                    type="button"
                    onClick={() => {
                      publishNotice(selectedNotice);
                      closeModal();
                    }}
                    className="inline-flex items-center gap-2 rounded-lg bg-emerald-600 px-3 py-2.5 text-sm font-semibold text-white hover:bg-emerald-700"
                  >
                    <Send className="h-4 w-4" />
                    Publish
                  </button>
                )}
                <button
                  type="button"
                  onClick={() => {
                    const notice = selectedNotice;
                    closeModal();
                    openEdit(notice);
                  }}
                  className="inline-flex items-center gap-2 rounded-lg bg-violet-700 px-4 py-2.5 text-sm font-semibold text-white hover:bg-violet-800"
                >
                  <Pencil className="h-4 w-4" />
                  Edit Notice
                </button>
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
