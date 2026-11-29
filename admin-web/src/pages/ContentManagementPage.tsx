import { useMemo, useState } from 'react';
import {
  Search,
  Plus,
  LayoutGrid,
  List,
  FileText,
  BookOpen,
  GraduationCap,
  ClipboardList,
  Image,
  MoreHorizontal,
  Eye,
  Pencil,
  Trash2,
  Copy,
  Clock3,
  CheckCircle2,
  Archive,
  X,
  UploadCloud,
  ChevronDown,
  ArrowUpRight,
  Sparkles,
  CalendarDays,
  Filter,
  Globe,
  FileCheck2,
  BookMarked,
  ExternalLink,
} from 'lucide-react';

type ContentStatus = 'Published' | 'Draft' | 'Archived';
type ContentCategory =
  | 'Study Material'
  | 'Assignments'
  | 'Announcements'
  | 'Resources'
  | 'Syllabus';

interface ContentItem {
  id: number;
  title: string;
  description: string;
  category: ContentCategory;
  status: ContentStatus;
  subject: string;
  audience: string;
  updatedAt: string;
  author: string;
  color: string;
  icon: typeof FileText;
  featured?: boolean;
}

const initialContent: ContentItem[] = [
  {
    id: 1,
    title: 'Computer Networks',
    description: 'Unit-wise notes covering network models, protocols and transmission.',
    category: 'Study Material',
    status: 'Published',
    subject: 'Computer Networks',
    audience: 'All IT Students',
    updatedAt: 'Today, 10:30 AM',
    author: 'IT Department',
    color: 'blue',
    icon: BookOpen,
    featured: true,
  },
  {
    id: 2,
    title: 'Semester V Assignment',
    description: 'Submission guidelines and questions for the current assignment.',
    category: 'Assignments',
    status: 'Published',
    subject: 'Network Security',
    audience: 'Semester V',
    updatedAt: 'Yesterday',
    author: 'Faculty Admin',
    color: 'violet',
    icon: ClipboardList,
  },
  {
    id: 3,
    title: 'Mid-Semester Examination Notice',
    description: 'Important instructions, examination schedule and student guidelines.',
    category: 'Announcements',
    status: 'Published',
    subject: 'General',
    audience: 'All IT Students',
    updatedAt: '2 days ago',
    author: 'HOD, IT',
    color: 'amber',
    icon: FileText,
  },
  {
    id: 4,
    title: 'Programming Lab Resources',
    description: 'Reference links, practice exercises and lab preparation material.',
    category: 'Resources',
    status: 'Draft',
    subject: 'Python Programming',
    audience: 'Semester V',
    updatedAt: '3 days ago',
    author: 'IT Department',
    color: 'emerald',
    icon: GraduationCap,
  },
  {
    id: 5,
    title: 'Updated Semester Syllabus',
    description: 'A consolidated reference for subjects and unit-wise topics.',
    category: 'Syllabus',
    status: 'Published',
    subject: 'All Subjects',
    audience: 'Semester V',
    updatedAt: '4 days ago',
    author: 'Faculty Admin',
    color: 'rose',
    icon: BookMarked,
  },
  {
    id: 6,
    title: 'Practical Submission Guidelines',
    description: 'Checklist for completing and submitting practical journals.',
    category: 'Assignments',
    status: 'Draft',
    subject: 'Network Security',
    audience: 'Semester V',
    updatedAt: '5 days ago',
    author: 'Faculty Admin',
    color: 'violet',
    icon: ClipboardList,
  },
  {
    id: 7,
    title: 'Library Reference Collection',
    description: 'Useful textbooks and reference material for IT students.',
    category: 'Resources',
    status: 'Archived',
    subject: 'General',
    audience: 'All IT Students',
    updatedAt: 'Last month',
    author: 'IT Department',
    color: 'emerald',
    icon: BookOpen,
  },
  {
    id: 8,
    title: 'Academic Calendar Overview',
    description: 'Academic milestones, planned activities and important dates.',
    category: 'Announcements',
    status: 'Published',
    subject: 'General',
    audience: 'All IT Students',
    updatedAt: '1 week ago',
    author: 'HOD, IT',
    color: 'amber',
    icon: CalendarDays,
  },
];

const categories: ContentCategory[] = [
  'Study Material',
  'Assignments',
  'Announcements',
  'Resources',
  'Syllabus',
];

const categoryStyles: Record<string, string> = {
  'Study Material': 'bg-blue-50 text-blue-700 ring-blue-100',
  Assignments: 'bg-violet-50 text-violet-700 ring-violet-100',
  Announcements: 'bg-amber-50 text-amber-700 ring-amber-100',
  Resources: 'bg-emerald-50 text-emerald-700 ring-emerald-100',
  Syllabus: 'bg-rose-50 text-rose-700 ring-rose-100',
};

const iconStyles: Record<string, string> = {
  blue: 'bg-blue-50 text-blue-600',
  violet: 'bg-violet-50 text-violet-600',
  amber: 'bg-amber-50 text-amber-600',
  emerald: 'bg-emerald-50 text-emerald-600',
  rose: 'bg-rose-50 text-rose-600',
};

const statusStyles: Record<ContentStatus, string> = {
  Published: 'bg-emerald-50 text-emerald-700',
  Draft: 'bg-amber-50 text-amber-700',
  Archived: 'bg-slate-100 text-slate-600',
};

const emptyForm = {
  title: '',
  description: '',
  category: 'Study Material' as ContentCategory,
  subject: 'General',
  audience: 'All IT Students',
  status: 'Draft' as ContentStatus,
};

export const ContentManagementPage = () => {
  const [content, setContent] = useState<ContentItem[]>(initialContent);
  const [activeFilter, setActiveFilter] = useState('All Content');
  const [search, setSearch] = useState('');
  const [categoryFilter, setCategoryFilter] = useState('All Categories');
  const [view, setView] = useState<'grid' | 'list'>('grid');
  const [modalOpen, setModalOpen] = useState(false);
  const [editingId, setEditingId] = useState<number | null>(null);
  const [selectedContent, setSelectedContent] = useState<ContentItem | null>(null);
  const [menuId, setMenuId] = useState<number | null>(null);
  const [form, setForm] = useState(emptyForm);
  const [notice, setNotice] = useState('');

  const counts = useMemo(
    () => ({
      all: content.length,
      published: content.filter((item) => item.status === 'Published').length,
      drafts: content.filter((item) => item.status === 'Draft').length,
      archived: content.filter((item) => item.status === 'Archived').length,
    }),
    [content]
  );

  const filteredContent = useMemo(() => {
    const query = search.trim().toLowerCase();

    return content.filter((item) => {
      const matchesStatus =
        activeFilter === 'All Content' ||
        (activeFilter === 'Published' && item.status === 'Published') ||
        (activeFilter === 'Drafts' && item.status === 'Draft') ||
        (activeFilter === 'Archived' && item.status === 'Archived');

      const matchesCategory =
        categoryFilter === 'All Categories' ||
        item.category === categoryFilter;

      const matchesSearch =
        !query ||
        [
          item.title,
          item.description,
          item.category,
          item.subject,
          item.author,
        ].some((value) => value.toLowerCase().includes(query));

      return matchesStatus && matchesCategory && matchesSearch;
    });
  }, [content, activeFilter, categoryFilter, search]);

  const openCreate = () => {
    setEditingId(null);
    setForm(emptyForm);
    setModalOpen(true);
  };

  const openEdit = (item: ContentItem) => {
    setEditingId(item.id);
    setForm({
      title: item.title,
      description: item.description,
      category: item.category,
      subject: item.subject,
      audience: item.audience,
      status: item.status,
    });
    setModalOpen(true);
    setMenuId(null);
  };

  const saveContent = (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();

    if (!form.title.trim()) {
      setNotice('Please enter a title.');
      return;
    }

    if (editingId !== null) {
      setContent((previous) =>
        previous.map((item) =>
          item.id === editingId
            ? {
                ...item,
                ...form,
                title: form.title.trim(),
                description: form.description.trim(),
                updatedAt: 'Just now',
              }
            : item
        )
      );
      setNotice('Content updated successfully.');
    } else {
      const newItem: ContentItem = {
        id: Date.now(),
        ...form,
        title: form.title.trim(),
        description: form.description.trim(),
        updatedAt: 'Just now',
        author: 'Faculty Admin',
        color:
          form.category === 'Study Material'
            ? 'blue'
            : form.category === 'Assignments'
              ? 'violet'
              : form.category === 'Announcements'
                ? 'amber'
                : form.category === 'Resources'
                  ? 'emerald'
                  : 'rose',
        icon:
          form.category === 'Study Material'
            ? BookOpen
            : form.category === 'Assignments'
              ? ClipboardList
              : form.category === 'Announcements'
                ? FileText
                : form.category === 'Resources'
                  ? GraduationCap
                  : BookMarked,
      };

      setContent((previous) => [newItem, ...previous]);
      setActiveFilter('All Content');
      setNotice('New content created successfully.');
    }

    setModalOpen(false);
    setEditingId(null);
  };

  const changeStatus = (id: number, status: ContentStatus) => {
    setContent((previous) =>
      previous.map((item) =>
        item.id === id
          ? { ...item, status, updatedAt: 'Just now' }
          : item
      )
    );
    setMenuId(null);
    setNotice(`Content moved to ${status.toLowerCase()}.`);
  };

  const deleteContent = (item: ContentItem) => {
    if (!window.confirm(`Delete "${item.title}" from this local preview?`)) {
      return;
    }

    setContent((previous) => previous.filter((entry) => entry.id !== item.id));
    setMenuId(null);
    setNotice('Content deleted from the local preview.');
  };

  const duplicateContent = (item: ContentItem) => {
    const copy: ContentItem = {
      ...item,
      id: Date.now(),
      title: `${item.title} (Copy)`,
      status: 'Draft',
      updatedAt: 'Just now',
      featured: false,
    };

    setContent((previous) => [copy, ...previous]);
    setActiveFilter('All Content');
    setMenuId(null);
    setNotice('A draft copy has been created.');
  };

  const exportCSV = () => {
    const escapeCSV = (value: string) =>
      `"${value.replace(/"/g, '""')}"`;

    const rows = [
      ['Title', 'Category', 'Subject', 'Audience', 'Status', 'Author'],
      ...filteredContent.map((item) => [
        item.title,
        item.category,
        item.subject,
        item.audience,
        item.status,
        item.author,
      ]),
    ];

    const csv = rows.map((row) => row.map(escapeCSV).join(',')).join('\n');
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');

    link.href = url;
    link.download = 'mygpm-content.csv';
    link.click();

    URL.revokeObjectURL(url);
    setNotice('Content list exported as CSV.');
  };

  return (
    <div className="min-h-screen bg-[#f7f8fc] px-4 py-6 sm:px-6 lg:px-8">
      <div className="mx-auto max-w-[1500px] space-y-6">
        {/* Page heading */}
        <div className="flex flex-col justify-between gap-4 lg:flex-row lg:items-center">
          <div>
            <div className="mb-2 flex items-center gap-2 text-xs font-semibold text-slate-400">
              <span>Academic Operations</span>
              <span>/</span>
              <span className="text-indigo-600">Content Management</span>
            </div>
            <h1 className="text-2xl font-extrabold tracking-tight text-slate-900 sm:text-3xl">
              Content Studio
            </h1>
            <p className="mt-2 max-w-2xl text-sm leading-6 text-slate-500">
              Create, organise and publish learning materials for your students.
            </p>
          </div>

          <div className="flex flex-wrap items-center gap-2">
            <button
              type="button"
              onClick={exportCSV}
              className="inline-flex items-center gap-2 rounded-xl border border-slate-200 bg-white px-4 py-2.5 text-sm font-semibold text-slate-700 shadow-sm transition hover:bg-slate-50"
            >
              <FileCheck2 size={16} />
              Export
            </button>
            <button
              type="button"
              onClick={openCreate}
              className="inline-flex items-center gap-2 rounded-xl bg-indigo-600 px-4 py-2.5 text-sm font-semibold text-white shadow-lg shadow-indigo-200 transition hover:bg-indigo-700"
            >
              <Plus size={17} />
              Create Content
            </button>
          </div>
        </div>

        {/* Demo mode notice */}
        <div className="flex items-start gap-3 rounded-2xl border border-indigo-100 bg-indigo-50/70 px-4 py-3">
          <div className="mt-0.5 rounded-lg bg-white p-2 text-indigo-600 shadow-sm">
            <Sparkles size={17} />
          </div>
          <div className="min-w-0 flex-1">
            <p className="text-sm font-bold text-indigo-950">
              Content workspace
            </p>
            <p className="mt-1 text-xs leading-5 text-indigo-800/80">
              This is a local demo with sample content. Changes are temporary and
              are not published to the student app or saved to the database.
            </p>
          </div>
          <span className="shrink-0 rounded-full bg-white px-2.5 py-1 text-[10px] font-bold uppercase tracking-wide text-indigo-700 ring-1 ring-indigo-100">
            Preview
          </span>
        </div>

        {/* Summary cards */}
        <div className="grid grid-cols-2 gap-3 xl:grid-cols-4">
          <SummaryCard
            title="Total Content"
            value={counts.all}
            subtitle="Across all categories"
            icon={LayoutGrid}
            tone="indigo"
            trend="Workspace overview"
          />
          <SummaryCard
            title="Published"
            value={counts.published}
            subtitle="Available in the preview"
            icon={Globe}
            tone="emerald"
            trend="Published items"
          />
          <SummaryCard
            title="Drafts"
            value={counts.drafts}
            subtitle="Still being prepared"
            icon={Pencil}
            tone="amber"
            trend="Needs review"
          />
          <SummaryCard
            title="Archived"
            value={counts.archived}
            subtitle="Kept for reference"
            icon={Archive}
            tone="violet"
            trend="Stored items"
          />
        </div>

        {/* Featured workspace banner */}
        <div className="relative overflow-hidden rounded-3xl bg-gradient-to-r from-[#202d66] via-[#3948a6] to-[#6c63d9] p-6 text-white shadow-xl shadow-indigo-100 sm:p-8">
          <div className="pointer-events-none absolute -right-10 -top-20 h-64 w-64 rounded-full border-[35px] border-white/5" />
          <div className="pointer-events-none absolute -bottom-28 right-36 h-64 w-64 rounded-full bg-indigo-300/10 blur-2xl" />

          <div className="relative flex flex-col justify-between gap-6 lg:flex-row lg:items-center">
            <div className="max-w-2xl">
              <div className="mb-3 inline-flex items-center gap-2 rounded-full border border-white/15 bg-white/10 px-3 py-1.5 text-[11px] font-semibold text-indigo-100">
                <Sparkles size={13} />
                YOUR ACADEMIC RESOURCE HUB
              </div>
              <h2 className="text-2xl font-bold tracking-tight sm:text-3xl">
                Great learning starts with great content.
              </h2>
              <p className="mt-3 max-w-xl text-sm leading-6 text-indigo-100/80">
                Keep notes, assignments, notices and resources organised in one
                place. Prepare your content and review it before publishing.
              </p>
              <button
                type="button"
                onClick={openCreate}
                className="mt-5 inline-flex items-center gap-2 rounded-xl bg-white px-4 py-2.5 text-sm font-bold text-indigo-700 transition hover:bg-indigo-50"
              >
                Create something new
                <ArrowUpRight size={16} />
              </button>
            </div>

            <div className="hidden shrink-0 items-center justify-center lg:flex">
              <div className="relative flex h-36 w-36 items-center justify-center rounded-[2rem] border border-white/20 bg-white/10 shadow-inner backdrop-blur-sm">
                <div className="absolute right-3 top-3 rounded-lg bg-amber-300 p-2 text-amber-950 shadow-lg">
                  <FileText size={19} />
                </div>
                <div className="absolute bottom-4 left-3 rounded-lg bg-emerald-300 p-2 text-emerald-950 shadow-lg">
                  <BookOpen size={19} />
                </div>
                <div className="flex h-20 w-20 items-center justify-center rounded-2xl bg-white text-indigo-600 shadow-xl">
                  <GraduationCap size={42} strokeWidth={1.6} />
                </div>
              </div>
            </div>
          </div>
        </div>

        {/* Main workspace */}
        <div className="space-y-5">
          <div className="flex flex-col justify-between gap-4 xl:flex-row xl:items-end">
            <div>
              <h2 className="text-lg font-extrabold text-slate-900">
                Your content library
              </h2>
              <p className="mt-1 text-sm text-slate-500">
                Browse and manage your academic materials.
              </p>
            </div>

            <div className="flex flex-wrap items-center gap-2">
              <div className="relative min-w-[210px] flex-1 sm:flex-none">
                <Search
                  size={17}
                  className="absolute left-3 top-1/2 -translate-y-1/2 text-slate-400"
                />
                <input
                  value={search}
                  onChange={(event) => setSearch(event.target.value)}
                  placeholder="Search content..."
                  className="w-full rounded-xl border border-slate-200 bg-white py-2.5 pl-10 pr-3 text-sm outline-none transition placeholder:text-slate-400 focus:border-indigo-400 focus:ring-4 focus:ring-indigo-50 sm:w-64"
                />
              </div>

              <div className="relative">
                <Filter
                  size={15}
                  className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-slate-400"
                />
                <select
                  value={categoryFilter}
                  onChange={(event) => setCategoryFilter(event.target.value)}
                  className="appearance-none rounded-xl border border-slate-200 bg-white py-2.5 pl-9 pr-9 text-sm font-medium text-slate-600 outline-none focus:border-indigo-400"
                  aria-label="Filter by category"
                >
                  <option>All Categories</option>
                  {categories.map((category) => (
                    <option key={category}>{category}</option>
                  ))}
                </select>
                <ChevronDown
                  size={14}
                  className="pointer-events-none absolute right-3 top-1/2 -translate-y-1/2 text-slate-400"
                />
              </div>

              <div className="flex items-center rounded-xl border border-slate-200 bg-white p-1">
                <button
                  type="button"
                  aria-label="Grid view"
                  onClick={() => setView('grid')}
                  className={`rounded-lg p-2 transition ${
                    view === 'grid'
                      ? 'bg-indigo-50 text-indigo-600'
                      : 'text-slate-400 hover:text-slate-700'
                  }`}
                >
                  <LayoutGrid size={17} />
                </button>
                <button
                  type="button"
                  aria-label="List view"
                  onClick={() => setView('list')}
                  className={`rounded-lg p-2 transition ${
                    view === 'list'
                      ? 'bg-indigo-50 text-indigo-600'
                      : 'text-slate-400 hover:text-slate-700'
                  }`}
                >
                  <List size={17} />
                </button>
              </div>
            </div>
          </div>

          {/* Status tabs */}
          <div className="flex gap-2 overflow-x-auto border-b border-slate-200 pb-0.5">
            {[
              { label: 'All Content', count: counts.all },
              { label: 'Published', count: counts.published },
              { label: 'Drafts', count: counts.drafts },
              { label: 'Archived', count: counts.archived },
            ].map((tab) => (
              <button
                key={tab.label}
                type="button"
                onClick={() => setActiveFilter(tab.label)}
                className={`-mb-px inline-flex shrink-0 items-center gap-2 border-b-2 px-3 py-3 text-sm font-semibold transition ${
                  activeFilter === tab.label
                    ? 'border-indigo-600 text-indigo-700'
                    : 'border-transparent text-slate-500 hover:text-slate-800'
                }`}
              >
                {tab.label}
                <span
                  className={`rounded-md px-1.5 py-0.5 text-[10px] font-bold ${
                    activeFilter === tab.label
                      ? 'bg-indigo-100 text-indigo-700'
                      : 'bg-slate-100 text-slate-500'
                  }`}
                >
                  {tab.count}
                </span>
              </button>
            ))}
          </div>

          {/* Content cards */}
          {filteredContent.length === 0 ? (
            <div className="rounded-2xl border border-dashed border-slate-300 bg-white px-6 py-16 text-center">
              <div className="mx-auto flex h-14 w-14 items-center justify-center rounded-2xl bg-slate-100 text-slate-400">
                <Search size={24} />
              </div>
              <h3 className="mt-4 font-bold text-slate-800">
                No content found
              </h3>
              <p className="mt-1 text-sm text-slate-500">
                Try changing your search or filters.
              </p>
              <button
                type="button"
                onClick={() => {
                  setSearch('');
                  setCategoryFilter('All Categories');
                  setActiveFilter('All Content');
                }}
                className="mt-4 text-sm font-semibold text-indigo-600 hover:text-indigo-800"
              >
                Clear all filters
              </button>
            </div>
          ) : (
            <div
              className={
                view === 'grid'
                  ? 'grid gap-4 sm:grid-cols-2 2xl:grid-cols-3'
                  : 'flex flex-col gap-3'
              }
            >
              {filteredContent.map((item) => {
                const Icon = item.icon;

                return (
                  <article
                    key={item.id}
                    className={`group relative rounded-2xl border border-slate-200/80 bg-white transition duration-200 hover:-translate-y-0.5 hover:border-indigo-200 hover:shadow-xl hover:shadow-slate-200/50 ${
                      view === 'list' ? 'p-4' : 'p-5'
                    }`}
                  >
                    <div
                      className={`flex ${
                        view === 'list'
                          ? 'flex-col gap-4 sm:flex-row sm:items-center'
                          : 'flex-col'
                      }`}
                    >
                      <div
                        className={`flex min-w-0 flex-1 gap-3 ${
                          view === 'list' ? 'items-center' : 'items-start'
                        }`}
                      >
                        <div
                          className={`flex h-12 w-12 shrink-0 items-center justify-center rounded-2xl ${
                            iconStyles[item.color]
                          }`}
                        >
                          <Icon size={23} strokeWidth={1.8} />
                        </div>

                        <div className="min-w-0 flex-1">
                          <div className="flex flex-wrap items-center gap-2">
                            <h3 className="break-words text-sm font-bold text-slate-900">
                              {item.title}
                            </h3>
                            {item.featured && (
                              <span className="inline-flex items-center gap-1 rounded-md bg-indigo-50 px-1.5 py-0.5 text-[9px] font-bold uppercase tracking-wide text-indigo-600">
                                <Sparkles size={10} />
                                Featured
                              </span>
                            )}
                          </div>
                          <p className="mt-1.5 line-clamp-2 text-xs leading-5 text-slate-500">
                            {item.description}
                          </p>
                        </div>
                      </div>

                      <div
                        className={`flex items-center gap-2 ${
                          view === 'list'
                            ? 'sm:ml-auto'
                            : 'mt-4 justify-between'
                        }`}
                      >
                        <span
                          className={`rounded-lg px-2.5 py-1 text-[10px] font-bold ring-1 ring-inset ${
                            categoryStyles[item.category]
                          }`}
                        >
                          {item.category}
                        </span>

                        <div className="relative">
                          <button
                            type="button"
                            aria-label={`Actions for ${item.title}`}
                            onClick={() =>
                              setMenuId(menuId === item.id ? null : item.id)
                            }
                            className="rounded-lg p-2 text-slate-400 transition hover:bg-slate-100 hover:text-slate-700"
                          >
                            <MoreHorizontal size={19} />
                          </button>

                          {menuId === item.id && (
                            <div className="absolute right-0 top-10 z-30 w-48 rounded-xl border border-slate-200 bg-white p-1.5 shadow-xl">
                              <MenuButton
                                icon={Eye}
                                label="Preview details"
                                onClick={() => {
                                  setSelectedContent(item);
                                  setMenuId(null);
                                }}
                              />
                              <MenuButton
                                icon={Pencil}
                                label="Edit content"
                                onClick={() => openEdit(item)}
                              />
                              <MenuButton
                                icon={Copy}
                                label="Duplicate as draft"
                                onClick={() => duplicateContent(item)}
                              />
                              {item.status !== 'Published' && (
                                <MenuButton
                                  icon={CheckCircle2}
                                  label="Publish"
                                  onClick={() =>
                                    changeStatus(item.id, 'Published')
                                  }
                                />
                              )}
                              {item.status !== 'Archived' && (
                                <MenuButton
                                  icon={Archive}
                                  label="Archive"
                                  onClick={() =>
                                    changeStatus(item.id, 'Archived')
                                  }
                                />
                              )}
                              <div className="my-1 border-t border-slate-100" />
                              <MenuButton
                                icon={Trash2}
                                label="Delete"
                                danger
                                onClick={() => deleteContent(item)}
                              />
                            </div>
                          )}
                        </div>
                      </div>

                      <div
                        className={`flex flex-wrap items-center gap-2 ${
                          view === 'list'
                            ? 'sm:w-40 sm:justify-end'
                            : 'mt-4'
                        }`}
                      >
                        <span
                          className={`inline-flex items-center gap-1.5 rounded-lg px-2.5 py-1.5 text-[10px] font-bold ${
                            statusStyles[item.status]
                          }`}
                        >
                          <span
                            className={`h-1.5 w-1.5 rounded-full ${
                              item.status === 'Published'
                                ? 'bg-emerald-500'
                                : item.status === 'Draft'
                                  ? 'bg-amber-500'
                                  : 'bg-slate-400'
                            }`}
                          />
                          {item.status}
                        </span>
                        <span className="text-[10px] text-slate-400">
                          {item.updatedAt}
                        </span>
                      </div>
                    </div>

                    <div
                      className={`mt-4 border-t border-slate-100 pt-3 ${
                        view === 'list'
                          ? 'flex flex-wrap items-center justify-between gap-2'
                          : ''
                      }`}
                    >
                      <div className="flex flex-wrap items-center gap-x-4 gap-y-2 text-[11px] text-slate-500">
                        <span className="inline-flex items-center gap-1.5">
                          <BookOpen size={13} className="text-slate-400" />
                          {item.subject}
                        </span>
                        <span className="inline-flex items-center gap-1.5">
                          <GraduationCap
                            size={14}
                            className="text-slate-400"
                          />
                          {item.audience}
                        </span>
                      </div>

                      <button
                        type="button"
                        onClick={() => setSelectedContent(item)}
                        className={`mt-3 inline-flex items-center gap-1.5 text-xs font-bold text-indigo-600 transition hover:text-indigo-800 ${
                          view === 'list' ? 'sm:mt-0' : ''
                        }`}
                      >
                        View details
                        <ArrowUpRight size={14} />
                      </button>
                    </div>
                  </article>
                );
              })}
            </div>
          )}

          <div className="flex flex-col justify-between gap-2 pb-4 text-xs text-slate-400 sm:flex-row sm:items-center">
            <span>
              Showing {filteredContent.length} of {content.length} content items
            </span>
            <span className="inline-flex items-center gap-1.5">
              <Clock3 size={13} />
              Local preview workspace
            </span>
          </div>
        </div>

        {/* Create / edit modal */}
        {modalOpen && (
          <div
            className="fixed inset-0 z-50 flex items-center justify-center overflow-y-auto bg-slate-950/50 p-4 backdrop-blur-sm"
            onMouseDown={(event) => {
              if (event.target === event.currentTarget) {
                setModalOpen(false);
              }
            }}
          >
            <div className="my-auto w-full max-w-2xl overflow-hidden rounded-3xl bg-white shadow-2xl">
              <div className="flex items-start justify-between border-b border-slate-100 px-6 py-5 sm:px-8">
                <div>
                  <div className="mb-2 flex h-10 w-10 items-center justify-center rounded-xl bg-indigo-50 text-indigo-600">
                    {editingId !== null ? (
                      <Pencil size={19} />
                    ) : (
                      <Plus size={20} />
                    )}
                  </div>
                  <h2 className="text-xl font-extrabold text-slate-900">
                    {editingId !== null ? 'Edit content' : 'Create new content'}
                  </h2>
                  <p className="mt-1 text-sm text-slate-500">
                    Add the details for your academic resource.
                  </p>
                </div>
                <button
                  type="button"
                  onClick={() => setModalOpen(false)}
                  className="rounded-xl p-2 text-slate-400 hover:bg-slate-100 hover:text-slate-700"
                  aria-label="Close form"
                >
                  <X size={20} />
                </button>
              </div>

              <form onSubmit={saveContent} className="space-y-5 p-6 sm:p-8">
                <div>
                  <label className="mb-2 block text-xs font-bold text-slate-700">
                    Content title <span className="text-rose-500">*</span>
                  </label>
                  <input
                    required
                    value={form.title}
                    onChange={(event) =>
                      setForm({ ...form, title: event.target.value })
                    }
                    placeholder="e.g. Unit 3 Study Notes"
                    className="w-full rounded-xl border border-slate-200 px-4 py-3 text-sm outline-none transition focus:border-indigo-400 focus:ring-4 focus:ring-indigo-50"
                  />
                </div>

                <div>
                  <label className="mb-2 block text-xs font-bold text-slate-700">
                    Description
                  </label>
                  <textarea
                    rows={3}
                    value={form.description}
                    onChange={(event) =>
                      setForm({ ...form, description: event.target.value })
                    }
                    placeholder="Briefly describe what students will find here..."
                    className="w-full resize-y rounded-xl border border-slate-200 px-4 py-3 text-sm outline-none transition focus:border-indigo-400 focus:ring-4 focus:ring-indigo-50"
                  />
                </div>

                <div className="grid gap-4 sm:grid-cols-2">
                  <div>
                    <label className="mb-2 block text-xs font-bold text-slate-700">
                      Content category
                    </label>
                    <select
                      value={form.category}
                      onChange={(event) =>
                        setForm({
                          ...form,
                          category: event.target.value as ContentCategory,
                        })
                      }
                      className="w-full rounded-xl border border-slate-200 bg-white px-3 py-3 text-sm outline-none focus:border-indigo-400"
                    >
                      {categories.map((category) => (
                        <option key={category}>{category}</option>
                      ))}
                    </select>
                  </div>

                  <div>
                    <label className="mb-2 block text-xs font-bold text-slate-700">
                      Subject
                    </label>
                    <select
                      value={form.subject}
                      onChange={(event) =>
                        setForm({ ...form, subject: event.target.value })
                      }
                      className="w-full rounded-xl border border-slate-200 bg-white px-3 py-3 text-sm outline-none focus:border-indigo-400"
                    >
                      <option>General</option>
                      <option>Computer Networks</option>
                      <option>Network Security</option>
                      <option>Python Programming</option>
                      <option>Operating Systems</option>
                      <option>All Subjects</option>
                    </select>
                  </div>

                  <div>
                    <label className="mb-2 block text-xs font-bold text-slate-700">
                      Student audience
                    </label>
                    <select
                      value={form.audience}
                      onChange={(event) =>
                        setForm({ ...form, audience: event.target.value })
                      }
                      className="w-full rounded-xl border border-slate-200 bg-white px-3 py-3 text-sm outline-none focus:border-indigo-400"
                    >
                      <option>All IT Students</option>
                      <option>Semester V</option>
                      <option>Semester VI</option>
                      <option>First Shift</option>
                      <option>Second Shift</option>
                      <option>CRs Only</option>
                    </select>
                  </div>

                  <div>
                    <label className="mb-2 block text-xs font-bold text-slate-700">
                      Initial status
                    </label>
                    <select
                      value={form.status}
                      onChange={(event) =>
                        setForm({
                          ...form,
                          status: event.target.value as ContentStatus,
                        })
                      }
                      className="w-full rounded-xl border border-slate-200 bg-white px-3 py-3 text-sm outline-none focus:border-indigo-400"
                    >
                      <option value="Draft">Draft</option>
                      <option value="Published">Published</option>
                    </select>
                  </div>
                </div>

                <div className="rounded-xl border border-dashed border-slate-200 bg-slate-50 p-4">
                  <div className="flex items-start gap-3">
                    <div className="rounded-lg bg-white p-2 text-slate-500 shadow-sm">
                      <UploadCloud size={19} />
                    </div>
                    <div>
                      <p className="text-xs font-bold text-slate-700">
                        Attachments
                      </p>
                      <p className="mt-1 text-xs leading-5 text-slate-500">
                        File uploads are not connected in this demo. The real
                        upload workflow can be added with backend storage later.
                      </p>
                    </div>
                  </div>
                </div>

                <div className="flex flex-col-reverse gap-3 border-t border-slate-100 pt-5 sm:flex-row sm:justify-end">
                  <button
                    type="button"
                    onClick={() => setModalOpen(false)}
                    className="rounded-xl border border-slate-200 px-5 py-3 text-sm font-semibold text-slate-600 hover:bg-slate-50"
                  >
                    Cancel
                  </button>
                  <button
                    type="submit"
                    className="inline-flex items-center justify-center gap-2 rounded-xl bg-indigo-600 px-5 py-3 text-sm font-bold text-white shadow-lg shadow-indigo-100 hover:bg-indigo-700"
                  >
                    <CheckCircle2 size={16} />
                    {editingId !== null ? 'Save changes' : 'Create content'}
                  </button>
                </div>
              </form>
            </div>
          </div>
        )}

        {/* Content details modal */}
        {selectedContent && (
          <div
            className="fixed inset-0 z-50 flex items-center justify-center overflow-y-auto bg-slate-950/50 p-4 backdrop-blur-sm"
            onMouseDown={(event) => {
              if (event.target === event.currentTarget) {
                setSelectedContent(null);
              }
            }}
          >
            <div className="my-auto w-full max-w-lg overflow-hidden rounded-3xl bg-white shadow-2xl">
              <div className="bg-gradient-to-br from-indigo-700 to-violet-600 p-6 text-white">
                <div className="flex items-start justify-between gap-4">
                  <div className="flex h-12 w-12 items-center justify-center rounded-2xl bg-white/15">
                    <selectedContent.icon size={25} />
                  </div>
                  <button
                    type="button"
                    onClick={() => setSelectedContent(null)}
                    className="rounded-lg p-2 text-white/80 hover:bg-white/10 hover:text-white"
                    aria-label="Close details"
                  >
                    <X size={19} />
                  </button>
                </div>
                <p className="mt-5 text-xs font-semibold text-indigo-100">
                  {selectedContent.category}
                </p>
                <h2 className="mt-1 text-2xl font-extrabold">
                  {selectedContent.title}
                </h2>
                <p className="mt-3 text-sm leading-6 text-indigo-100">
                  {selectedContent.description || 'No description provided.'}
                </p>
              </div>

              <div className="space-y-4 p-6">
                <DetailRow label="Status">
                  <span
                    className={`rounded-lg px-2.5 py-1 text-xs font-bold ${
                      statusStyles[selectedContent.status]
                    }`}
                  >
                    {selectedContent.status}
                  </span>
                </DetailRow>
                <DetailRow label="Subject">
                  {selectedContent.subject}
                </DetailRow>
                <DetailRow label="Audience">
                  {selectedContent.audience}
                </DetailRow>
                <DetailRow label="Created by">
                  {selectedContent.author}
                </DetailRow>
                <DetailRow label="Last updated">
                  {selectedContent.updatedAt}
                </DetailRow>

                <div className="rounded-xl bg-amber-50 p-3 text-xs leading-5 text-amber-800">
                  <strong>Preview only:</strong> This item is sample content.
                  It is not connected to student-facing storage or publishing.
                </div>

                <div className="flex gap-3 pt-1">
                  <button
                    type="button"
                    onClick={() => {
                      const item = selectedContent;
                      setSelectedContent(null);
                      openEdit(item);
                    }}
                    className="inline-flex flex-1 items-center justify-center gap-2 rounded-xl bg-indigo-600 px-4 py-3 text-sm font-bold text-white hover:bg-indigo-700"
                  >
                    <Pencil size={16} />
                    Edit content
                  </button>
                  <button
                    type="button"
                    onClick={() => setSelectedContent(null)}
                    className="rounded-xl border border-slate-200 px-4 py-3 text-sm font-semibold text-slate-600 hover:bg-slate-50"
                  >
                    Close
                  </button>
                </div>
              </div>
            </div>
          </div>
        )}

        {notice && (
          <div className="fixed bottom-5 right-5 z-[60] flex max-w-sm items-start gap-3 rounded-2xl border border-slate-200 bg-white px-4 py-3 shadow-xl">
            <CheckCircle2 size={18} className="mt-0.5 shrink-0 text-emerald-500" />
            <p className="flex-1 text-sm font-medium text-slate-700">
              {notice}
            </p>
            <button
              type="button"
              onClick={() => setNotice('')}
              className="text-slate-400 hover:text-slate-700"
              aria-label="Dismiss message"
            >
              <X size={16} />
            </button>
          </div>
        )}
      </div>
    </div>
  );
};

function SummaryCard({
  title,
  value,
  subtitle,
  icon: Icon,
  tone,
  trend,
}: {
  title: string;
  value: number;
  subtitle: string;
  icon: typeof FileText;
  tone: 'indigo' | 'emerald' | 'amber' | 'violet';
  trend: string;
}) {
  const tones = {
    indigo: 'bg-indigo-50 text-indigo-600',
    emerald: 'bg-emerald-50 text-emerald-600',
    amber: 'bg-amber-50 text-amber-600',
    violet: 'bg-violet-50 text-violet-600',
  };

  return (
    <div className="rounded-2xl border border-slate-200/80 bg-white p-4 shadow-sm transition hover:-translate-y-0.5 hover:shadow-md sm:p-5">
      <div className="flex items-start justify-between gap-3">
        <div>
          <p className="text-xs font-semibold text-slate-500">{title}</p>
          <p className="mt-2 text-3xl font-extrabold tracking-tight text-slate-900">
            {value}
          </p>
        </div>
        <div className={`rounded-xl p-3 ${tones[tone]}`}>
          <Icon size={20} />
        </div>
      </div>
      <p className="mt-2 text-[11px] text-slate-500">{subtitle}</p>
      <div className="mt-4 border-t border-slate-100 pt-3">
        <span className="text-[10px] font-semibold text-slate-400">
          {trend}
        </span>
      </div>
    </div>
  );
}

function MenuButton({
  icon: Icon,
  label,
  onClick,
  danger = false,
}: {
  icon: typeof FileText;
  label: string;
  onClick: () => void;
  danger?: boolean;
}) {
  return (
    <button
      type="button"
      onClick={onClick}
      className={`flex w-full items-center gap-2.5 rounded-lg px-3 py-2 text-left text-xs font-semibold transition ${
        danger
          ? 'text-rose-600 hover:bg-rose-50'
          : 'text-slate-600 hover:bg-slate-50 hover:text-slate-900'
      }`}
    >
      <Icon size={14} />
      {label}
    </button>
  );
}

function DetailRow({
  label,
  children,
}: {
  label: string;
  children: React.ReactNode;
}) {
  return (
    <div className="flex items-center justify-between gap-4">
      <span className="text-xs font-medium text-slate-500">{label}</span>
      <span className="text-right text-xs font-bold text-slate-800">
        {children}
      </span>
    </div>
  );
}