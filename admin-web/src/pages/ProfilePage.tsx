import { useState } from 'react';
import {
  ArrowUpRight,
  BadgeCheck,
  Bell,
  BookOpen,
  BriefcaseBusiness,
  CalendarDays,
  Camera,
  Check,
  ChevronRight,
  CircleHelp,
  Clock3,
  Edit3,
  GraduationCap,
  Globe,
  LockKeyhole,
  Mail,
  MapPin,
  Phone,
  Save,
  Settings,
  ShieldCheck,
  Smartphone,
  Sparkles,
  UserRound,
  X,
} from 'lucide-react';

type ProfileDetails = {
  name: string;
  role: string;
  department: string;
  email: string;
  phone: string;
  employeeId: string;
  qualification: string;
  experience: string;
  location: string;
  bio: string;
};

const defaultProfile: ProfileDetails = {
  name: 'Teacher / Admin',
  role: 'Faculty Member',
  department: 'Information Technology',
  email: 'teacher@example.com',
  phone: '+91 00000 00000',
  employeeId: 'Not configured',
  qualification: 'Not added yet',
  experience: 'Not added yet',
  location: 'Mumbai, Maharashtra',
  bio: 'Welcome to your MyGPM faculty profile. Add a short introduction about your teaching experience, academic interests and subjects.',
};

const activityItems = [
  {
    icon: BookOpen,
    title: 'Academic workspace',
    description: 'Manage academic terms and teaching resources.',
    color: 'bg-blue-50 text-blue-600',
    tab: 'academic-terms',
  },
  {
    icon: CalendarDays,
    title: 'Timetable',
    description: 'Review classes and teaching schedules.',
    color: 'bg-violet-50 text-violet-600',
    tab: 'timetable',
  },
  {
    icon: Bell,
    title: 'Notices & circulars',
    description: 'Manage department announcements.',
    color: 'bg-amber-50 text-amber-600',
    tab: 'notices',
  },
];

interface ProfilePageProps {
  onNavigate?: (tab: string) => void;
}

export function ProfilePage({ onNavigate }: ProfilePageProps) {
  const [profile, setProfile] = useState<ProfileDetails>(defaultProfile);
  const [editing, setEditing] = useState(false);
  const [draft, setDraft] = useState<ProfileDetails>(defaultProfile);
  const [savedMessage, setSavedMessage] = useState('');
  const [activeSection, setActiveSection] = useState('overview');

  const openEditor = () => {
    setDraft(profile);
    setEditing(true);
    setSavedMessage('');
  };

  const saveProfile = () => {
    setProfile(draft);
    setEditing(false);
    setSavedMessage('Profile preview updated successfully.');
  };

  const updateDraft = (field: keyof ProfileDetails, value: string) => {
    setDraft((current) => ({ ...current, [field]: value }));
  };

  const navigate = (tab: string) => {
    onNavigate?.(tab);
  };

  return (
    <div className="min-h-screen bg-[#f5f7fc] text-slate-800">
      <div className="mx-auto max-w-[1450px] space-y-6 p-4 sm:p-6 lg:p-8">

        {/* Page heading */}
        <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
          <div>
            <div className="mb-2 flex items-center gap-2 text-[10px] font-bold uppercase tracking-[0.16em] text-[#5772dc]">
              <UserRound size={13} />
              Account centre
            </div>
            <h1 className="text-2xl font-black tracking-tight text-[#202b3c] sm:text-3xl">
              My Profile
            </h1>
            <p className="mt-2 max-w-xl text-xs leading-5 text-slate-500 sm:text-sm">
              Your professional identity, account details and teaching workspace in one place.
            </p>
          </div>

          <button
            onClick={openEditor}
            className="inline-flex items-center justify-center gap-2 self-start rounded-xl bg-[#315be8] px-5 py-3 text-xs font-bold text-white shadow-lg shadow-blue-200/60 transition hover:-translate-y-0.5 hover:bg-[#2549c8] sm:self-auto"
          >
            <Edit3 size={15} />
            Edit profile
          </button>
        </div>

        {savedMessage && (
          <div className="flex items-center gap-2 rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-xs font-semibold text-emerald-700">
            <Check size={15} />
            {savedMessage}
            <button
              onClick={() => setSavedMessage('')}
              className="ml-auto rounded-lg p-1 hover:bg-emerald-100"
              aria-label="Dismiss message"
            >
              <X size={14} />
            </button>
          </div>
        )}

        {/* Hero profile card */}
        <section className="overflow-hidden rounded-[26px] border border-slate-200/70 bg-white shadow-sm">
          <div className="relative h-36 overflow-hidden bg-gradient-to-r from-[#19284b] via-[#2c4380] to-[#6278d8] sm:h-44">
            <div className="absolute -right-12 -top-24 h-64 w-64 rounded-full border border-white/15" />
            <div className="absolute right-20 -top-16 h-48 w-48 rounded-full border border-white/10" />
            <div className="absolute bottom-[-75px] left-[42%] h-40 w-40 rounded-full bg-blue-300/20 blur-3xl" />

            <div className="absolute left-5 top-5 inline-flex items-center gap-2 rounded-full border border-white/20 bg-white/10 px-3 py-1.5 text-[10px] font-semibold text-white backdrop-blur-sm sm:left-7 sm:top-7">
              <Sparkles size={12} />
              MYGPM FACULTY SPACE
            </div>

            <button
              type="button"
              title="Cover photo preview only"
              className="absolute right-4 top-4 flex h-9 w-9 items-center justify-center rounded-xl border border-white/20 bg-white/10 text-white transition hover:bg-white/20 sm:right-7 sm:top-7"
            >
              <Camera size={16} />
            </button>
          </div>

          <div className="px-5 pb-6 sm:px-8">
            <div className="relative flex flex-col gap-4 pt-5 sm:flex-row sm:items-center sm:justify-between">
              <div className="flex items-end gap-4">
                <div className="relative flex h-24 w-24 shrink-0 items-center justify-center rounded-[25px] border-4 border-white bg-gradient-to-br from-[#e4eaff] to-[#cbd6ff] text-3xl font-black text-[#3559d7] shadow-lg sm:h-28 sm:w-28 sm:rounded-[30px]">
                  {profile.name.trim().charAt(0).toUpperCase() || 'T'}
                  <span className="absolute -bottom-1 -right-1 flex h-8 w-8 items-center justify-center rounded-full border-[3px] border-white bg-emerald-500 text-white">
                    <BadgeCheck size={15} />
                  </span>
                </div>

                <div className="min-w-0 pb-1">
                  <h2 className="break-words text-xl font-black tracking-tight text-slate-800 sm:text-2xl">
                    {profile.name}
                  </h2>
                  <p className="mt-1 text-xs font-semibold text-[#526bd0]">
                    {profile.role}
                  </p>
                  <p className="mt-1.5 flex items-center gap-1.5 text-[11px] text-slate-500">
                    <MapPin size={12} />
                    {profile.location}
                  </p>
                </div>
              </div>

              <button
                onClick={openEditor}
                className="inline-flex items-center justify-center gap-2 rounded-xl border border-slate-200 px-4 py-2.5 text-xs font-bold text-slate-600 transition hover:border-blue-200 hover:bg-blue-50 hover:text-blue-700"
              >
                <Edit3 size={14} />
                Edit details
              </button>
            </div>

            <div className="mt-6 grid grid-cols-1 gap-3 border-t border-slate-100 pt-5 sm:grid-cols-3">
              <div className="flex items-center gap-3 rounded-xl bg-slate-50 p-3.5">
                <span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-blue-50 text-blue-600">
                  <GraduationCap size={19} />
                </span>
                <div className="min-w-0">
                  <p className="text-[10px] text-slate-400">Department</p>
                  <p className="mt-1 truncate text-xs font-bold text-slate-700">
                    {profile.department}
                  </p>
                </div>
              </div>

              <div className="flex items-center gap-3 rounded-xl bg-slate-50 p-3.5">
                <span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-violet-50 text-violet-600">
                  <BriefcaseBusiness size={18} />
                </span>
                <div className="min-w-0">
                  <p className="text-[10px] text-slate-400">Employee ID</p>
                  <p className="mt-1 truncate text-xs font-bold text-slate-700">
                    {profile.employeeId}
                  </p>
                </div>
              </div>

              <div className="flex items-center gap-3 rounded-xl bg-slate-50 p-3.5">
                <span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-emerald-50 text-emerald-600">
                  <ShieldCheck size={19} />
                </span>
                <div className="min-w-0">
                  <p className="text-[10px] text-slate-400">Account access</p>
                  <p className="mt-1 truncate text-xs font-bold text-slate-700">
                    Authenticated portal
                  </p>
                </div>
              </div>
            </div>
          </div>
        </section>

        {/* Section tabs */}
        <div className="flex gap-1 overflow-x-auto rounded-2xl border border-slate-200/80 bg-white p-2 shadow-sm">
          {[
            { id: 'overview', label: 'Overview', icon: UserRound },
            { id: 'professional', label: 'Professional', icon: GraduationCap },
            { id: 'account', label: 'Account & security', icon: ShieldCheck },
          ].map((item) => {
            const Icon = item.icon;
            const active = activeSection === item.id;

            return (
              <button
                key={item.id}
                onClick={() => setActiveSection(item.id)}
                className={`inline-flex shrink-0 items-center gap-2 rounded-xl px-4 py-3 text-xs font-bold transition ${
                  active
                    ? 'bg-[#eaf0ff] text-[#3158db]'
                    : 'text-slate-500 hover:bg-slate-50 hover:text-slate-800'
                }`}
              >
                <Icon size={15} />
                {item.label}
              </button>
            );
          })}
        </div>

        {/* Main content */}
        {activeSection === 'overview' && (
          <div className="grid grid-cols-1 items-start gap-5">

            <div className="space-y-5">
              {/* About */}
              <section className="rounded-2xl border border-slate-200/80 bg-white p-5 shadow-sm sm:p-6">
                <div className="flex items-center justify-between gap-3">
                  <div>
                    <h3 className="text-sm font-extrabold text-slate-800">About me</h3>
                    <p className="mt-1 text-[11px] text-slate-400">
                      Your introduction to the academic community
                    </p>
                  </div>
                  <button
                    onClick={openEditor}
                    aria-label="Edit introduction"
                    className="rounded-lg p-2 text-slate-400 transition hover:bg-blue-50 hover:text-blue-600"
                  >
                    <Edit3 size={15} />
                  </button>
                </div>

                <p className="mt-5 text-xs leading-7 text-slate-600">
                  {profile.bio}
                </p>

                <div className="mt-5 flex flex-wrap gap-2">
                  <span className="rounded-full bg-blue-50 px-3 py-1.5 text-[10px] font-bold text-blue-700">
                    Faculty
                  </span>
                  <span className="rounded-full bg-violet-50 px-3 py-1.5 text-[10px] font-bold text-violet-700">
                    {profile.department}
                  </span>
                  <span className="rounded-full bg-emerald-50 px-3 py-1.5 text-[10px] font-bold text-emerald-700">
                    MyGPM Portal
                  </span>
                </div>
              </section>

              {/* Contact details */}
              <section className="rounded-2xl border border-slate-200/80 bg-white p-5 shadow-sm sm:p-6">
                <div className="mb-5 flex items-center justify-between">
                  <div>
                    <h3 className="text-sm font-extrabold text-slate-800">Contact information</h3>
                    <p className="mt-1 text-[11px] text-slate-400">
                      How the institution can reach you
                    </p>
                  </div>
                  <span className="flex h-9 w-9 items-center justify-center rounded-xl bg-blue-50 text-blue-600">
                    <Mail size={17} />
                  </span>
                </div>

                <div className="space-y-4">
                  <div className="flex items-start gap-3">
                    <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg bg-slate-50 text-slate-500">
                      <Mail size={16} />
                    </span>
                    <div className="min-w-0 flex-1">
                      <p className="text-[10px] font-medium text-slate-400">Email address</p>
                      <p className="mt-1 break-all text-xs font-semibold text-slate-700">
                        {profile.email}
                      </p>
                    </div>
                  </div>

                  <div className="flex items-start gap-3">
                    <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg bg-slate-50 text-slate-500">
                      <Phone size={16} />
                    </span>
                    <div className="min-w-0 flex-1">
                      <p className="text-[10px] font-medium text-slate-400">Phone number</p>
                      <p className="mt-1 text-xs font-semibold text-slate-700">
                        {profile.phone}
                      </p>
                    </div>
                  </div>

                  <div className="flex items-start gap-3">
                    <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg bg-slate-50 text-slate-500">
                      <Globe size={16} />
                    </span>
                    <div className="min-w-0 flex-1">
                      <p className="text-[10px] font-medium text-slate-400">Institution</p>
                      <p className="mt-1 text-xs font-semibold text-slate-700">
                        Government Polytechnic Mumbai
                      </p>
                    </div>
                  </div>
                </div>
              </section>

              {/* Professional information */}
              <section className="rounded-2xl border border-slate-200/80 bg-white p-5 shadow-sm sm:p-6">
                <div className="flex items-center justify-between">
                  <div>
                    <h3 className="text-sm font-extrabold text-slate-800">Professional details</h3>
                    <p className="mt-1 text-[11px] text-slate-400">
                      Academic and employment information
                    </p>
                  </div>
                  <button
                    onClick={() => setActiveSection('professional')}
                    className="inline-flex items-center gap-1 text-[11px] font-bold text-blue-600 hover:text-blue-800"
                  >
                    View all <ArrowUpRight size={13} />
                  </button>
                </div>

                <div className="mt-5 grid grid-cols-1 gap-3 sm:grid-cols-2">
                  {[
                    { label: 'Qualification', value: profile.qualification },
                    { label: 'Teaching experience', value: profile.experience },
                    { label: 'Department', value: profile.department },
                    { label: 'Employee ID', value: profile.employeeId },
                  ].map((item) => (
                    <div key={item.label} className="rounded-xl border border-slate-100 bg-slate-50/70 p-4">
                      <p className="text-[10px] text-slate-400">{item.label}</p>
                      <p className="mt-2 break-words text-xs font-bold text-slate-700">
                        {item.value}
                      </p>
                    </div>
                  ))}
                </div>
              </section>
            </div>

            {/* Right column */}
            <div className="space-y-5">
              <section className="rounded-2xl border border-slate-200/80 bg-white p-5 shadow-sm sm:p-6">
                <div className="flex items-center justify-between">
                  <div>
                    <h3 className="text-sm font-extrabold text-slate-800">Quick access</h3>
                    <p className="mt-1 text-[11px] text-slate-400">
                      Jump back into your workspace
                    </p>
                  </div>
                  <Sparkles size={17} className="text-amber-500" />
                </div>

                <div className="mt-4 space-y-2">
                  {activityItems.map((item) => {
                    const Icon = item.icon;

                    return (
                      <button
                        key={item.tab}
                        onClick={() => navigate(item.tab)}
                        className="group flex w-full items-center gap-3 rounded-xl border border-slate-100 p-3 text-left transition hover:border-blue-100 hover:bg-blue-50/50"
                      >
                        <span className={`flex h-10 w-10 shrink-0 items-center justify-center rounded-xl ${item.color}`}>
                          <Icon size={18} />
                        </span>
                        <span className="min-w-0 flex-1">
                          <span className="block text-xs font-bold text-slate-700">
                            {item.title}
                          </span>
                          <span className="mt-1 block text-[10px] leading-4 text-slate-400">
                            {item.description}
                          </span>
                        </span>
                        <ChevronRight size={16} className="shrink-0 text-slate-300 transition group-hover:translate-x-0.5 group-hover:text-blue-600" />
                      </button>
                    );
                  })}
                </div>
              </section>

              {/* Mobile app inspired card */}
              <section className="relative overflow-hidden rounded-2xl bg-gradient-to-br from-[#172546] via-[#273f7d] to-[#526fe1] p-5 text-white shadow-lg shadow-indigo-200/40 sm:p-6">
                <div className="absolute -right-12 -top-10 h-40 w-40 rounded-full border border-white/10" />
                <div className="relative">
                  <div className="flex items-center gap-2 text-[10px] font-bold uppercase tracking-[0.15em] text-blue-100">
                    <Smartphone size={14} />
                    Mobile experience
                  </div>

                  <h3 className="mt-4 text-lg font-black leading-6">
                    Your campus,<br />right in your pocket.
                  </h3>
                  <p className="mt-2 text-[11px] leading-5 text-blue-100/80">
                    A mobile-inspired layout keeps important account details and shortcuts easy to access on smaller screens.
                  </p>

                  <div className="mt-5 rounded-[22px] border border-white/15 bg-white/10 p-3 backdrop-blur-sm">
                    <div className="mx-auto mb-3 h-1 w-10 rounded-full bg-white/40" />
                    <div className="rounded-2xl bg-white p-3 text-slate-800">
                      <div className="flex items-center gap-2.5">
                        <span className="flex h-10 w-10 items-center justify-center rounded-xl bg-[#e5ebff] text-sm font-black text-[#3559d7]">
                          {(profile.name.trim().charAt(0) || 'T').toUpperCase()}
                        </span>
                        <div className="min-w-0 flex-1">
                          <p className="truncate text-xs font-extrabold">{profile.name}</p>
                          <p className="mt-1 truncate text-[10px] text-slate-400">{profile.role}</p>
                        </div>
                        <BadgeCheck size={17} className="shrink-0 text-emerald-500" />
                      </div>

                      <div className="mt-3 grid grid-cols-3 gap-1.5">
                        {[
                          { icon: BookOpen, label: 'Classes' },
                          { icon: CalendarDays, label: 'Timetable' },
                          { icon: Bell, label: 'Notices' },
                        ].map((item) => {
                          const Icon = item.icon;
                          return (
                            <div key={item.label} className="rounded-xl bg-slate-50 px-1 py-2.5 text-center">
                              <Icon size={15} className="mx-auto text-[#4264dc]" />
                              <p className="mt-1.5 text-[9px] font-bold text-slate-600">{item.label}</p>
                            </div>
                          );
                        })}
                      </div>

                      <div className="mt-3 flex items-center justify-between border-t border-slate-100 pt-3">
                        <span className="text-[10px] font-semibold text-slate-400">MyGPM faculty</span>
                        <span className="inline-flex items-center gap-1 text-[10px] font-bold text-[#4264dc]">
                          View profile <ArrowUpRight size={11} />
                        </span>
                      </div>
                    </div>
                  </div>

                  <p className="mt-3 text-[9px] leading-4 text-blue-100/70">
                    Design preview only. This is not a live phone app or an installed APK.
                  </p>
                </div>
              </section>

              {/* Account shortcuts */}
              <section className="rounded-2xl border border-slate-200/80 bg-white p-5 shadow-sm">
                <h3 className="text-sm font-extrabold text-slate-800">Account shortcuts</h3>
                <p className="mt-1 text-[11px] text-slate-400">
                  Manage your portal preferences
                </p>

                <div className="mt-4 space-y-1">
                  <button
                    onClick={() => navigate('settings')}
                    className="flex w-full items-center gap-3 rounded-xl px-3 py-3 text-left transition hover:bg-slate-50"
                  >
                    <Settings size={16} className="text-slate-500" />
                    <span className="flex-1 text-xs font-semibold text-slate-700">Portal settings</span>
                    <ChevronRight size={15} className="text-slate-400" />
                  </button>
                  <button
                    onClick={() => setActiveSection('account')}
                    className="flex w-full items-center gap-3 rounded-xl px-3 py-3 text-left transition hover:bg-slate-50"
                  >
                    <LockKeyhole size={16} className="text-slate-500" />
                    <span className="flex-1 text-xs font-semibold text-slate-700">Account & security</span>
                    <ChevronRight size={15} className="text-slate-400" />
                  </button>
                  <button
                    onClick={() => setSavedMessage('For account assistance, contact your portal administrator.')}
                    className="flex w-full items-center gap-3 rounded-xl px-3 py-3 text-left transition hover:bg-slate-50"
                  >
                    <CircleHelp size={16} className="text-slate-500" />
                    <span className="flex-1 text-xs font-semibold text-slate-700">Help & support</span>
                    <ChevronRight size={15} className="text-slate-400" />
                  </button>
                </div>
              </section>
            </div>
          </div>
        )}

        {/* Professional section */}
        {activeSection === 'professional' && (
          <section className="rounded-2xl border border-slate-200/80 bg-white p-5 shadow-sm sm:p-7">
            <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
              <div>
                <h2 className="text-lg font-black text-slate-800">Professional information</h2>
                <p className="mt-1 text-xs text-slate-500">
                  Maintain your academic and employment details.
                </p>
              </div>
              <button onClick={openEditor} className="inline-flex items-center justify-center gap-2 self-start rounded-xl bg-[#315be8] px-4 py-3 text-xs font-bold text-white hover:bg-[#2549c8]">
                <Edit3 size={14} /> Edit details
              </button>
            </div>

            <div className="mt-6 grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
              {[
                { label: 'Professional title', value: profile.role, icon: BriefcaseBusiness },
                { label: 'Department', value: profile.department, icon: GraduationCap },
                { label: 'Employee ID', value: profile.employeeId, icon: ShieldCheck },
                { label: 'Qualification', value: profile.qualification, icon: BookOpen },
                { label: 'Experience', value: profile.experience, icon: Clock3 },
                { label: 'Work location', value: profile.location, icon: MapPin },
              ].map((item) => {
                const Icon = item.icon;
                return (
                  <div key={item.label} className="rounded-2xl border border-slate-100 bg-slate-50/70 p-5">
                    <Icon size={20} className="text-[#4264dc]" />
                    <p className="mt-4 text-[11px] text-slate-400">{item.label}</p>
                    <p className="mt-1.5 break-words text-sm font-bold text-slate-800">{item.value}</p>
                  </div>
                );
              })}
            </div>

            <div className="mt-5 rounded-xl border border-dashed border-slate-200 p-4">
              <p className="text-xs font-bold text-slate-700">Professional introduction</p>
              <p className="mt-2 text-xs leading-6 text-slate-500">{profile.bio}</p>
            </div>
          </section>
        )}

        {/* Account section */}
        {activeSection === 'account' && (
          <section className="rounded-2xl border border-slate-200/80 bg-white p-5 shadow-sm sm:p-7">
            <div className="flex items-start gap-3">
              <div className="flex h-11 w-11 shrink-0 items-center justify-center rounded-xl bg-emerald-50 text-emerald-600">
                <ShieldCheck size={21} />
              </div>
              <div>
                <h2 className="text-lg font-black text-slate-800">Account & security</h2>
                <p className="mt-1 text-xs leading-5 text-slate-500">
                  Your profile is part of the authenticated MyGPM portal. Security changes must be connected to the authentication provider.
                </p>
              </div>
            </div>

            <div className="mt-6 space-y-3">
              {[
                { title: 'Portal access', detail: 'Authentication is handled by the portal session.', icon: LockKeyhole },
                { title: 'Contact details', detail: 'Review the email address and phone number saved in your profile.', icon: Mail },
                { title: 'Personal information', detail: 'Keep your professional details accurate and up to date.', icon: UserRound },
              ].map((item) => {
                const Icon = item.icon;
                return (
                  <div key={item.title} className="flex items-start gap-3 rounded-xl border border-slate-100 p-4">
                    <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg bg-slate-50 text-slate-600">
                      <Icon size={17} />
                    </span>
                    <div className="flex-1">
                      <p className="text-xs font-bold text-slate-800">{item.title}</p>
                      <p className="mt-1 text-[11px] leading-5 text-slate-500">{item.detail}</p>
                    </div>
                  </div>
                );
              })}
            </div>

            <div className="mt-5 rounded-xl border border-amber-100 bg-amber-50 p-4">
              <p className="text-xs font-bold text-amber-800">Demo limitation</p>
              <p className="mt-1.5 text-[11px] leading-5 text-amber-700">
                Profile edits currently update this page's local state only. They do not change your Supabase user, password, email or real account records.
              </p>
            </div>

            <button onClick={openEditor} className="mt-5 inline-flex items-center gap-2 rounded-xl bg-[#315be8] px-4 py-3 text-xs font-bold text-white transition hover:bg-[#2549c8]">
              <Edit3 size={14} /> Edit profile details
            </button>
          </section>
        )}

        {/* Mobile bottom action bar */}
        <div className="sticky bottom-3 z-20 rounded-2xl border border-slate-200/80 bg-white/95 p-2 shadow-lg shadow-slate-900/5 backdrop-blur-xl sm:hidden">
          <div className="grid grid-cols-4 gap-1">
            {[
              { label: 'Home', icon: GraduationCap, tab: 'dashboard' },
              { label: 'Classes', icon: BookOpen, tab: 'timetable' },
              { label: 'Notices', icon: Bell, tab: 'notices' },
              { label: 'Profile', icon: UserRound, tab: 'profile' },
            ].map((item) => {
              const Icon = item.icon;
              const active = item.tab === 'profile';

              return (
                <button
                  key={item.label}
                  onClick={() => {
                    if (!active) navigate(item.tab);
                  }}
                  className={`flex flex-col items-center gap-1.5 rounded-xl px-1 py-2.5 text-[9px] font-bold transition ${
                    active ? 'bg-[#eaf0ff] text-[#3158db]' : 'text-slate-400 hover:bg-slate-50'
                  }`}
                >
                  <Icon size={18} />
                  {item.label}
                </button>
              );
            })}
          </div>
        </div>
      </div>

      {/* Edit profile modal */}
      {editing && (
        <div className="fixed inset-0 z-[100] flex items-center justify-center overflow-y-auto bg-slate-950/45 p-3 backdrop-blur-sm sm:p-5">
          <div className="my-auto w-full max-w-2xl overflow-hidden rounded-2xl bg-white shadow-2xl">
            <div className="flex items-start justify-between gap-3 border-b border-slate-100 bg-gradient-to-r from-[#f2f5ff] to-white p-5 sm:p-6">
              <div>
                <div className="mb-2 inline-flex items-center gap-1.5 text-[10px] font-bold uppercase tracking-wider text-[#4264dc]">
                  <Edit3 size={12} /> Profile editor
                </div>
                <h2 className="text-lg font-black text-slate-800">Edit your profile</h2>
                <p className="mt-1 text-xs text-slate-500">Update the details shown in your profile preview.</p>
              </div>
              <button
                onClick={() => setEditing(false)}
                className="rounded-lg p-2 text-slate-400 transition hover:bg-slate-100 hover:text-slate-700"
                aria-label="Close profile editor"
              >
                <X size={17} />
              </button>
            </div>

            <div className="max-h-[65vh] space-y-4 overflow-y-auto p-5 sm:p-6">
              <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
                {([
                  ['name', 'Display name'],
                  ['role', 'Professional title'],
                  ['department', 'Department'],
                  ['employeeId', 'Employee ID'],
                  ['email', 'Email address'],
                  ['phone', 'Phone number'],
                  ['qualification', 'Qualification'],
                  ['experience', 'Teaching experience'],
                  ['location', 'Location'],
                ] as [keyof ProfileDetails, string][]).map(([field, label]) => (
                  <label key={field} className="block">
                    <span className="mb-1.5 block text-[11px] font-bold text-slate-600">{label}</span>
                    <input
                      value={draft[field]}
                      onChange={(event) => updateDraft(field, event.target.value)}
                      className="h-11 w-full rounded-xl border border-slate-200 bg-white px-3 text-xs text-slate-700 outline-none transition placeholder:text-slate-400 focus:border-blue-400 focus:ring-4 focus:ring-blue-50"
                    />
                  </label>
                ))}
              </div>

              <label className="block">
                <span className="mb-1.5 block text-[11px] font-bold text-slate-600">About me</span>
                <textarea
                  value={draft.bio}
                  onChange={(event) => updateDraft('bio', event.target.value)}
                  rows={4}
                  className="w-full resize-y rounded-xl border border-slate-200 px-3 py-3 text-xs leading-6 text-slate-700 outline-none transition focus:border-blue-400 focus:ring-4 focus:ring-blue-50"
                />
              </label>

              <div className="rounded-xl border border-amber-100 bg-amber-50 p-3 text-[11px] leading-5 text-amber-800">
                Changes are saved to this page's local state only. Backend profile integration can be added separately.
              </div>
            </div>

            <div className="flex flex-col-reverse gap-2 border-t border-slate-100 bg-slate-50/70 p-4 sm:flex-row sm:justify-end sm:p-5">
              <button
                onClick={() => setEditing(false)}
                className="rounded-xl border border-slate-200 bg-white px-5 py-3 text-xs font-bold text-slate-600 transition hover:bg-slate-50"
              >
                Cancel
              </button>
              <button
                onClick={saveProfile}
                className="inline-flex items-center justify-center gap-2 rounded-xl bg-[#315be8] px-5 py-3 text-xs font-bold text-white shadow-md shadow-blue-200 transition hover:bg-[#2549c8]"
              >
                <Save size={14} /> Save profile preview
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
