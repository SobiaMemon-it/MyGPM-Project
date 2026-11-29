
import {
  Github,
  GraduationCap,
  BookOpen,
  CalendarCheck,
  Bell,
  Code2,
  ArrowUpRight,
  Linkedin,
  Users,
  ShieldCheck,
  Sparkles,
  ClipboardCheck,
  Layers3,
} from 'lucide-react';

const developers = [
  {
    initials: 'MK',
    name: 'Mariya Khan',
    role: 'Developer',
    description:
      'lorem ipsum dolor sit amet, consectetur adipiscing elit. Sed do eiusmod tempor incididunt ut labore et dolore magna aliqua.',
    linkedin: 'https://www.linkedin.com/in/mariya-khan-001/',
    github: 'https://github.com/MariyaKhan001',
    color: 'bg-blue-50 text-blue-600',
  },
  {
    initials: 'AA',
    name: 'Aman Agarwal',
    role: 'Developer',
    description:
      'abcdefghijklmnopqrstuvwxyz. Lorem ipsum dolor sit amet, consectetur adipiscing elit. Sed do eiusmod tempor incididunt ut labore et dolore magna aliqua.',
    linkedin: 'https://www.linkedin.com/in/aman-agarwal-0257a3407/',
    github: 'AMAN_GITHUB_URL',
    color: 'bg-violet-50 text-violet-600',
  },
  {
    initials: 'SM',
    name: 'Sobia Memon',
    role: 'Developer',
    description:
      'lorem ipsum dolor sit amet, consectetur adipiscing elit. Sed do eiusmod tempor incididunt ut labore et dolore magna aliqua.',
    linkedin: 'https://www.linkedin.com/in/sobia-memon-001/',
    github: 'https://github.com/SobiaMemon-it',
    color: 'bg-rose-50 text-rose-600',
  },
];

const features = [
  {
    icon: CalendarCheck,
    title: 'Attendance management',
    text: 'Make attendance information easier to access, review, and manage.',
    style: 'bg-blue-50 text-blue-600',
    number: '01',
  },
  {
    icon: BookOpen,
    title: 'Academic resources',
    text: 'Bring learning materials and important academic information together.',
    style: 'bg-violet-50 text-violet-600',
    number: '02',
  },
  {
    icon: Bell,
    title: 'Notices and updates',
    text: 'Help students stay informed about college announcements and notices.',
    style: 'bg-amber-50 text-amber-600',
    number: '03',
  },
  {
    icon: Users,
    title: 'Role-based access',
    text: 'Give students, class representatives, and teachers tools suited to their roles.',
    style: 'bg-emerald-50 text-emerald-600',
    number: '04',
  },
  {
    icon: ClipboardCheck,
    title: 'Timetables and planning',
    text: 'Keep schedules and academic planning information organised in one place.',
    style: 'bg-pink-50 text-pink-600',
    number: '05',
  },
  {
    icon: Layers3,
    title: 'One connected platform',
    text: 'Reduce the need to search across different places for everyday college information.',
    style: 'bg-cyan-50 text-cyan-600',
    number: '06',
  },
];

const technologies = [
  'React',
  'TypeScript',
  'Tailwind CSS',
  'Supabase',
  'Lucide Icons',
  'GitHub',
];

function ProfileLink({
  href,
  label,
  icon,
}: {
  href: string;
  label: string;
  icon: React.ReactNode;
}) {
  const isPlaceholder =
    !href ||
    href.includes('_URL') ||
    href === 'YOUR_LINKEDIN_URL';

  if (isPlaceholder) {
    return (
      <span
        title={`Add the actual ${label} URL in AboutMyGPMPage.tsx`}
        className="inline-flex cursor-not-allowed items-center gap-1.5 text-sm font-semibold text-slate-300"
      >
        {icon}
        {label}
      </span>
    );
  }

  return (
    <a
      href={href}
      target="_blank"
      rel="noopener noreferrer"
      className="inline-flex items-center gap-1.5 text-sm font-semibold text-[#3158db] transition hover:text-[#2445b8] hover:underline"
    >
      {icon}
      {label}
      <ArrowUpRight size={14} />
    </a>
  );
}

export function AboutMyGPMPage() {
  return (
    <div className="min-h-screen bg-slate-50 px-4 py-8 sm:px-8 sm:py-10">
      <div className="mx-auto max-w-7xl space-y-12">

        {/* Hero */}
        <section className="overflow-hidden rounded-3xl border border-[#e7eaf1] bg-white">
          <div className="relative overflow-hidden bg-gradient-to-br from-[#eaf0ff] via-white to-[#f7e7d6] px-6 py-14 text-center sm:px-12 sm:py-20">
            <div className="pointer-events-none absolute -right-12 -top-12 h-48 w-48 rounded-full bg-violet-200/30 blur-3xl" />
            <div className="pointer-events-none absolute -bottom-16 -left-10 h-48 w-48 rounded-full bg-blue-200/40 blur-3xl" />

            <div className="relative">
              <div className="mx-auto mb-5 flex h-16 w-16 items-center justify-center rounded-2xl bg-white text-[#3158db] shadow-md shadow-blue-100">
                <GraduationCap size={34} />
              </div>

              <p className="mb-3 text-xs font-bold uppercase tracking-[0.2em] text-[#3158db]">
                The story behind the platform
              </p>

              <h1 className="text-4xl font-bold tracking-tight text-[#202b3c] sm:text-5xl">
                About <span className="text-[#3158db]">MyGPM</span>
              </h1>

              <p className="mx-auto mt-5 max-w-2xl text-sm leading-7 text-[#667287] sm:text-base">
                A college management platform designed to bring
                essential academic information and everyday
                college tools into one organised experience for
                students, class representatives, and faculty.
              </p>

              <div className="mt-7 flex flex-wrap justify-center gap-3">
                <span className="inline-flex items-center gap-2 rounded-full border border-white bg-white/80 px-4 py-2 text-xs font-semibold text-slate-600 shadow-sm">
                  <Users size={15} className="text-blue-600" />
                  Built for college life
                </span>

                <span className="inline-flex items-center gap-2 rounded-full border border-white bg-white/80 px-4 py-2 text-xs font-semibold text-slate-600 shadow-sm">
                  <ShieldCheck size={15} className="text-emerald-600" />
                  Role-based access
                </span>

                <span className="inline-flex items-center gap-2 rounded-full border border-white bg-white/80 px-4 py-2 text-xs font-semibold text-slate-600 shadow-sm">
                  <Sparkles size={15} className="text-violet-600" />
                  Student project
                </span>
              </div>
            </div>
          </div>
        </section>

        {/* Team */}
        <section>
          <div className="mb-6">
            <p className="text-xs font-bold uppercase tracking-[0.16em] text-[#3158db]">
              Meet the team
            </p>

            <h2 className="mt-2 text-2xl font-bold text-[#202b3c] sm:text-3xl">
              The people behind MyGPM
            </h2>

            <p className="mt-2 text-sm leading-6 text-[#77849a]">
              Three developers, one shared vision.
            </p>
          </div>

          <div className="grid grid-cols-1 gap-5 md:grid-cols-3">
            {developers.map((developer) => (
              <article
                key={developer.initials}
                className="flex min-w-0 flex-col rounded-2xl border border-[#e7eaf1] bg-white p-6 shadow-sm transition duration-200 hover:-translate-y-1 hover:shadow-lg sm:p-7"
              >
                <div className="mb-5 flex h-16 w-16 items-center justify-center rounded-2xl bg-gradient-to-br from-[#eaf0ff] to-[#f0eaff] text-xl font-bold text-[#3158db]">
                  {developer.initials}
                </div>

                <h3 className="text-xl font-bold text-[#202b3c]">
                  {developer.name}
                </h3>

                <p className="mt-1 text-sm font-semibold text-[#3158db]">
                  {developer.role}
                </p>

                <p className="mt-4 flex-1 text-sm leading-7 text-[#667287]">
                  {developer.description}
                </p>

                <div className="mt-6 flex flex-wrap items-center gap-x-5 gap-y-3 border-t border-slate-100 pt-5">
                  <ProfileLink
                    href={developer.linkedin}
                    label="LinkedIn"
                    icon={<Linkedin size={16} />}
                  />

                  <ProfileLink
                    href={developer.github}
                    label="GitHub"
                    icon={<Github size={16} />}
                  />
                </div>
              </article>
            ))}
          </div>
        </section>

        {/* Why MyGPM */}
        <section className="overflow-hidden rounded-3xl border border-[#e7eaf1] bg-white">
          <div className="grid gap-8 p-6 sm:p-9 lg:grid-cols-[0.8fr_1.2fr] lg:items-center lg:p-10">
            <div>
              <div className="mb-4 flex h-12 w-12 items-center justify-center rounded-2xl bg-gradient-to-br from-blue-100 to-violet-100 text-[#3158db]">
                <Sparkles size={24} />
              </div>

              <p className="text-xs font-bold uppercase tracking-[0.16em] text-[#3158db]">
                Our purpose
              </p>

              <h2 className="mt-2 text-3xl font-bold leading-tight text-[#202b3c]">
                Why MyGPM?
              </h2>

              <p className="mt-4 text-sm leading-7 text-[#667287]">
                College life involves keeping track of schedules,
                attendance, notices, learning resources, and
                responsibilities. When information is scattered,
                managing it can become unnecessarily complicated.
              </p>

              <p className="mt-3 text-sm leading-7 text-[#667287]">
                MyGPM aims to make these everyday tasks more
                organised by bringing essential college tools
                together in one accessible platform. The goal is
                simple: less time searching for information and
                more time focusing on learning and teaching.
              </p>
            </div>

            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <div className="rounded-2xl bg-gradient-to-br from-blue-50 to-blue-100/60 p-5">
                <div className="mb-4 flex h-10 w-10 items-center justify-center rounded-xl bg-white text-blue-600 shadow-sm">
                  <CalendarCheck size={21} />
                </div>
                <h3 className="font-bold text-slate-800">
                  Better organisation
                </h3>
                <p className="mt-2 text-xs leading-6 text-slate-600">
                  Keep schedules, attendance, and academic
                  information easier to manage.
                </p>
              </div>

              <div className="rounded-2xl bg-gradient-to-br from-violet-50 to-violet-100/60 p-5">
                <div className="mb-4 flex h-10 w-10 items-center justify-center rounded-xl bg-white text-violet-600 shadow-sm">
                  <Users size={21} />
                </div>
                <h3 className="font-bold text-slate-800">
                  Connected roles
                </h3>
                <p className="mt-2 text-xs leading-6 text-slate-600">
                  Support students, class representatives, and
                  teachers with role-appropriate tools.
                </p>
              </div>

              <div className="rounded-2xl bg-gradient-to-br from-emerald-50 to-emerald-100/60 p-5">
                <div className="mb-4 flex h-10 w-10 items-center justify-center rounded-xl bg-white text-emerald-600 shadow-sm">
                  <BookOpen size={21} />
                </div>
                <h3 className="font-bold text-slate-800">
                  Easier access
                </h3>
                <p className="mt-2 text-xs leading-6 text-slate-600">
                  Make important notices and academic resources
                  easier to find.
                </p>
              </div>

              <div className="rounded-2xl bg-gradient-to-br from-amber-50 to-orange-100/60 p-5">
                <div className="mb-4 flex h-10 w-10 items-center justify-center rounded-xl bg-white text-amber-600 shadow-sm">
                  <Code2 size={21} />
                </div>
                <h3 className="font-bold text-slate-800">
                  Practical technology
                </h3>
                <p className="mt-2 text-xs leading-6 text-slate-600">
                  Apply software development to real academic
                  workflows and needs.
                </p>
              </div>
            </div>
          </div>
        </section>

        {/* Platform features */}
        <section>
          <div className="mb-6">
            <p className="text-xs font-bold uppercase tracking-[0.16em] text-[#3158db]">
              What we're building
            </p>

            <h2 className="mt-2 text-2xl font-bold text-[#202b3c] sm:text-3xl">
              One platform, essential tools
            </h2>

            <p className="mt-2 text-sm leading-6 text-[#77849a]">
              Designed around the information and tasks that
              matter throughout college life.
            </p>
          </div>

          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
            {features.map(({ icon: Icon, title, text, style, number }) => (
              <article
                key={title}
                className="rounded-2xl border border-[#e7eaf1] bg-white p-5 transition-shadow hover:shadow-md sm:p-6"
              >
                <div className="mb-5 flex items-center justify-between">
                  <div className={`flex h-11 w-11 items-center justify-center rounded-xl ${style}`}>
                    <Icon size={22} />
                  </div>

                  <span className="text-xs font-bold tracking-widest text-slate-300">
                    {number}
                  </span>
                </div>

                <h3 className="font-bold text-[#202b3c]">
                  {title}
                </h3>

                <p className="mt-2 text-sm leading-6 text-[#77849a]">
                  {text}
                </p>
              </article>
            ))}
          </div>
        </section>

        {/* Technology */}
        <section className="rounded-2xl border border-[#e7eaf1] bg-white p-6 sm:p-8">
          <div className="flex items-center gap-3">
            <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-[#eaf0ff] text-[#3158db]">
              <Code2 size={23} />
            </div>

            <div>
              <h2 className="text-xl font-bold text-[#202b3c]">
                Built with technology
              </h2>
              <p className="mt-1 text-sm text-[#77849a]">
                The tools behind the MyGPM experience.
              </p>
            </div>
          </div>

          <div className="mt-6 flex flex-wrap gap-2">
            {technologies.map((technology) => (
              <span
                key={technology}
                className="rounded-full border border-[#e7eaf1] bg-[#f6f8fc] px-4 py-2 text-xs font-semibold text-[#566174]"
              >
                {technology}
              </span>
            ))}
          </div>
        </section>

        <footer className="pb-4 text-center text-xs leading-6 text-[#8490a5]">
          MyGPM · Government Polytechnic, Mumbai
          <br />
          A student project built with purpose.
        </footer>
      </div>
    </div>
  );
}
