import { useMemo, useState } from 'react';
import projectData from './data/androidProject.json';

type FilterTab = 'semua' | 'kotlin' | 'gradle' | 'resource';

const GRADLE_CMD = 'cd android && gradle assembleDebug';

function formatBytes(bytes: number): string {
  if (bytes < 1024) return `${bytes} B`;
  const kb = bytes / 1024;
  return kb < 10 ? `${kb.toFixed(1)} KB` : `${Math.round(kb)} KB`;
}

function classifyFile(path: string): FilterTab {
  if (path.endsWith('.kt')) return 'kotlin';
  if (
    path.endsWith('.gradle.kts') ||
    path.endsWith('.toml') ||
    path.endsWith('.properties') ||
    path.endsWith('.pro') ||
    path.endsWith('.yml')
  ) {
    return 'gradle';
  }
  return 'resource';
}

function YanaLogoMark() {
  return (
    <svg
      width="32"
      height="32"
      viewBox="0 0 48 48"
      fill="none"
      aria-hidden="true"
      className="shrink-0"
    >
      <rect x="4" y="4" width="40" height="40" rx="10" fill="#1A0D0F" />
      <rect
        x="9"
        y="14"
        width="30"
        height="21"
        rx="4"
        stroke="#DC2626"
        strokeWidth="2.8"
      />
      <path d="M21 19.5L30 24.5L21 29.5V19.5Z" fill="#FFFFFF" />
      <rect x="18" y="38" width="12" height="2.4" rx="1.2" fill="#EF4444" />
    </svg>
  );
}

export default function App() {
  const [filter, setFilter] = useState<FilterTab>('semua');
  const [query, setQuery] = useState('');
  const [copiedCmd, setCopiedCmd] = useState(false);

  const filteredFiles = useMemo(() => {
    const q = query.trim().toLowerCase();
    return projectData.files.filter((file) => {
      const catOk = filter === 'semua' || classifyFile(file.path) === filter;
      const queryOk = q.length === 0 || file.path.toLowerCase().includes(q);
      return catOk && queryOk;
    });
  }, [filter, query]);

  const counts = useMemo(() => {
    const map: Record<FilterTab, number> = {
      semua: projectData.files.length,
      kotlin: 0,
      gradle: 0,
      resource: 0,
    };
    for (const file of projectData.files) {
      map[classifyFile(file.path)] += 1;
    }
    return map;
  }, []);

  const handleCopyCommand = async () => {
    try {
      await navigator.clipboard.writeText(GRADLE_CMD);
      setCopiedCmd(true);
      window.setTimeout(() => setCopiedCmd(false), 1800);
    } catch {
      setCopiedCmd(false);
    }
  };

  return (
    <div className="min-h-screen flex flex-col bg-[#0B090A] text-white">
      <header className="w-full border-b border-white/10">
        <div className="max-w-5xl mx-auto px-6 py-4 flex items-center justify-between gap-8">
          <a
            href="#top"
            className="flex items-center gap-2.5 whitespace-nowrap shrink-0"
          >
            <YanaLogoMark />
            <span className="font-display text-lg font-bold tracking-tight text-white">
              Yana <span className="text-[#EF4444]">TV</span>
            </span>
          </a>

          <nav className="hidden md:flex items-center gap-6 text-sm text-neutral-400">
            <a
              href="#fitur"
              className="hover:text-white transition-colors whitespace-nowrap shrink-0"
            >
              Fitur
            </a>
            <a
              href="#struktur"
              className="hover:text-white transition-colors whitespace-nowrap shrink-0"
            >
              Struktur File
            </a>
            <a
              href="#build"
              className="hover:text-white transition-colors whitespace-nowrap shrink-0"
            >
              Build APK
            </a>
          </nav>

          <a
            href="/yana-tv-android.zip"
            download="yana-tv-android.zip"
            className="px-4 py-2 text-xs font-medium text-white bg-[#DC2626] hover:bg-[#EF4444] rounded-lg transition-colors duration-150 whitespace-nowrap shrink-0"
          >
            Unduh Proyek (.zip)
          </a>
        </div>
      </header>

      <main
        id="top"
        className="flex-1 w-full max-w-5xl mx-auto px-6 py-14 md:py-20"
      >
        <section className="max-w-3xl mb-14">
          <p className="text-xs text-[#EF4444] tracking-wide mb-4">
            com.febri.tv · Kotlin · Jetpack Compose · AndroidX Media3 ExoPlayer
          </p>

          <h1 className="text-[clamp(2.1rem,4vw,3.25rem)] leading-[1.1] font-bold tracking-tight text-white mb-5 text-balance">
            Proyek Android native Yana TV siap dibangun menjadi APK
          </h1>

          <p className="text-base leading-relaxed text-neutral-300 max-w-[65ch] mb-8">
            Seluruh source code Android native telah dibuat di folder{' '}
            <span className="font-mono text-white">android/</span> lengkap
            dengan parser M3U/M3U8, XMLTV EPG, penyimpanan lokal, pemutar
            Media3 ExoPlayer, tema merah-putih, dan konfigurasi Gradle. Karena
            lingkungan pratinjau ini berjalan di Node.js tanpa JDK/Android SDK,
            APK perlu dibangun di Android Studio atau melalui GitHub Actions
            yang sudah disertakan.
          </p>

          <div className="flex flex-wrap items-center gap-3">
            <a
              href="/yana-tv-android.zip"
              download="yana-tv-android.zip"
              className="px-5 py-2.5 text-sm font-medium text-white bg-[#DC2626] hover:bg-[#EF4444] rounded-lg transition-colors duration-150 whitespace-nowrap shrink-0"
            >
              Unduh Proyek Android ({formatBytes(projectData.zipBytes)})
            </a>
            <a
              href="#struktur"
              className="px-5 py-2.5 text-sm font-medium text-neutral-200 border border-white/15 hover:border-[#EF4444]/70 rounded-lg transition-colors duration-150 whitespace-nowrap shrink-0"
            >
              Lihat {projectData.fileCount} File
            </a>
          </div>
        </section>

        <section
          aria-label="Ringkasan proyek"
          className="grid grid-cols-2 md:grid-cols-4 gap-4 border-y border-white/10 py-6 mb-14"
        >
          <div>
            <p className="text-xs text-neutral-400 mb-1">Total File</p>
            <p className="font-mono text-2xl font-medium tabular-nums text-white">
              {projectData.fileCount}
            </p>
          </div>
          <div>
            <p className="text-xs text-neutral-400 mb-1">Baris Kode</p>
            <p className="font-mono text-2xl font-medium tabular-nums text-white">
              {projectData.totalLines.toLocaleString('id-ID')}
            </p>
          </div>
          <div>
            <p className="text-xs text-neutral-400 mb-1">Target SDK</p>
            <p className="font-mono text-2xl font-medium tabular-nums text-white">
              API 34
            </p>
          </div>
          <div>
            <p className="text-xs text-neutral-400 mb-1">Min Android</p>
            <p className="font-mono text-2xl font-medium tabular-nums text-white">
              API 24
            </p>
          </div>
        </section>

        <section id="fitur" className="mb-16">
          <h2 className="text-xl font-bold tracking-tight text-white mb-6">
            Modul yang Diimplementasikan
          </h2>
          <div className="grid grid-cols-1 md:grid-cols-2 gap-x-10 gap-y-6">
            <div className="border-t border-white/10 pt-4">
              <h3 className="text-base font-semibold text-white mb-1.5">
                01. Parser Playlist M3U &amp; M3U8
              </h3>
              <p className="text-sm leading-relaxed text-neutral-400">
                Mendukung import dari URL dan file lokal (SAF), salinan offline,
                refresh, hapus, serta atribut #EXTM3U, #EXTINF, tvg-id,
                tvg-name, tvg-logo, dan group-title. URL playlist dipisahkan
                dari URL streaming channel.
              </p>
            </div>
            <div className="border-t border-white/10 pt-4">
              <h3 className="text-base font-semibold text-white mb-1.5">
                02. Pemutar Media3 ExoPlayer
              </h3>
              <p className="text-sm leading-relaxed text-neutral-400">
                Mendukung HLS, DASH, dan format umum dengan fullscreen, mode
                landscape, play/pause, kontrol volume/mute, ganti channel,
                indikator loading, penanganan error Bahasa Indonesia, dan tombol
                Coba Lagi. Tidak memutar otomatis.
              </p>
            </div>
            <div className="border-t border-white/10 pt-4">
              <h3 className="text-base font-semibold text-white mb-1.5">
                03. Beranda, Kategori, Favorit &amp; Riwayat
              </h3>
              <p className="text-sm leading-relaxed text-neutral-400">
                Navigasi bawah 4 tab dengan tema hitam-merah-putih, pencarian
                channel, kategori dinamis dari group-title, serta penyimpanan
                lokal favorit, riwayat, dan channel terakhir tanpa data palsu.
              </p>
            </div>
            <div className="border-t border-white/10 pt-4">
              <h3 className="text-base font-semibold text-white mb-1.5">
                04. EPG XMLTV &amp; Pengaturan
              </h3>
              <p className="text-sm leading-relaxed text-neutral-400">
                Parser XMLTV streaming hemat RAM yang mencocokkan jadwal lewat
                tvg-id tanpa mengarang acara. Pengaturan mencakup tema
                (Hitam &amp; Merah, AMOLED, Sistem), manajemen playlist, EPG, dan
                opsi pemutar.
              </p>
            </div>
          </div>
        </section>

        <section id="struktur" className="mb-16">
          <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 mb-5">
            <h2 className="text-xl font-bold tracking-tight text-white">
              Struktur File Android
            </h2>

            <div className="flex flex-wrap items-center gap-2">
              {(
                [
                  ['semua', `Semua (${counts.semua})`],
                  ['kotlin', `Kotlin (${counts.kotlin})`],
                  ['gradle', `Gradle (${counts.gradle})`],
                  ['resource', `Resource (${counts.resource})`],
                ] as const
              ).map(([key, label]) => (
                <button
                  key={key}
                  type="button"
                  onClick={() => setFilter(key)}
                  className={`px-3 py-1.5 text-xs font-medium rounded-md transition-colors duration-150 whitespace-nowrap shrink-0 cursor-pointer ${
                    filter === key
                      ? 'bg-[#DC2626] text-white'
                      : 'bg-[#141012] text-neutral-300 hover:text-white border border-white/10'
                  }`}
                >
                  {label}
                </button>
              ))}
            </div>
          </div>

          <input
            type="search"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Cari nama file, misalnya M3uParser atau PlayerScreen..."
            className="w-full px-4 py-2.5 mb-4 text-sm text-white placeholder-neutral-500 bg-[#141012] border border-white/10 rounded-lg focus:outline-none focus:border-[#EF4444]"
          />

          <div className="border border-white/10 rounded-lg bg-[#141012] overflow-hidden">
            <div className="max-h-96 overflow-y-auto divide-y divide-white/5">
              {filteredFiles.map((file) => (
                <div
                  key={file.path}
                  className="px-4 py-2.5 flex items-center justify-between gap-4 text-xs"
                >
                  <span className="font-mono text-neutral-200 truncate">
                    android/{file.path}
                  </span>
                  <div className="flex items-center gap-3 text-neutral-400 shrink-0 tabular-nums font-mono">
                    <span>{file.lines} baris</span>
                    <span aria-hidden="true">·</span>
                    <span className="w-14 text-right">
                      {formatBytes(file.size)}
                    </span>
                  </div>
                </div>
              ))}
              {filteredFiles.length === 0 && (
                <p className="px-4 py-8 text-center text-sm text-neutral-400">
                  Tidak ada file yang cocok dengan filter tersebut.
                </p>
              )}
            </div>
          </div>
        </section>

        <section
          id="build"
          className="border-t border-white/10 pt-10 grid grid-cols-1 md:grid-cols-3 gap-8"
        >
          <div>
            <h3 className="text-sm font-semibold text-white mb-2">
              01. Android Studio
            </h3>
            <p className="text-sm leading-relaxed text-neutral-400">
              Ekstrak file ZIP, buka folder di Android Studio, tunggu Gradle
              Sync selesai, lalu pilih{' '}
              <span className="text-neutral-200">Build → Build APK(s)</span>.
            </p>
          </div>

          <div>
            <h3 className="text-sm font-semibold text-white mb-2">
              02. GitHub Actions
            </h3>
            <p className="text-sm leading-relaxed text-neutral-400">
              Push isi folder <span className="font-mono text-white">android/</span>{' '}
              ke GitHub. Workflow{' '}
              <span className="font-mono text-neutral-200">android.yml</span>{' '}
              otomatis membangun Debug APK di tab Actions.
            </p>
          </div>

          <div>
            <h3 className="text-sm font-semibold text-white mb-2">
              03. Gradle CLI
            </h3>
            <div className="flex items-center justify-between gap-2 px-3 py-2 bg-[#141012] border border-white/10 rounded-lg">
              <code className="font-mono text-xs text-neutral-200 truncate">
                {GRADLE_CMD}
              </code>
              <button
                type="button"
                onClick={handleCopyCommand}
                className="px-2.5 py-1 text-xs font-medium text-white bg-white/10 hover:bg-white/20 rounded transition-colors whitespace-nowrap shrink-0 cursor-pointer"
              >
                {copiedCmd ? 'Disalin' : 'Salin'}
              </button>
            </div>
          </div>
        </section>
      </main>

      <footer className="w-full border-t border-white/10">
        <div className="max-w-5xl mx-auto px-6 py-5 flex flex-wrap items-center justify-between gap-4 text-xs text-neutral-500">
          <span>Yana TV · com.febri.tv</span>
          <span>app/build/outputs/apk/debug/app-debug.apk</span>
        </div>
      </footer>
    </div>
  );
}
