import { ChangeDetectionStrategy, Component, input } from '@angular/core';

export type NomIllustration =
  | 'connexion' | 'aucune-donnee' | 'aucun-eleve' | 'aucun-message'
  | 'aucune-note' | 'aucun-cours' | 'introuvable' | 'acces-refuse';

/**
 * Bibliotheque d'illustrations SVG de Scolaria — style geometrique plat,
 * palette « Indigo nuit », adaptee au mode clair et sombre (via classes Tailwind).
 * Chaque scene est vectorielle : nette a toutes les tailles, sans requete reseau.
 */
@Component({
  selector: 'app-illustration',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: { class: 'block', '[attr.aria-hidden]': 'false' },
  template: `
    @switch (nom()) {
      @case ('connexion') {
        <svg viewBox="0 0 340 260" class="h-auto w-full" role="img" aria-label="Établissement scolaire sécurisé">
          <defs>
            <linearGradient id="sx-hg-batiment" x1="0" y1="0" x2="0" y2="1">
              <stop offset="0" stop-color="#818CF8" /><stop offset="1" stop-color="#4F46E5" />
            </linearGradient>
            <linearGradient id="sx-hg-carte" x1="0" y1="0" x2="1" y2="1">
              <stop offset="0" stop-color="#1E293B" /><stop offset="1" stop-color="#111A2E" />
            </linearGradient>
          </defs>
          <!-- halo et anneau decoratif -->
          <circle cx="170" cy="128" r="116" fill="none" stroke="#312E81" stroke-width="1.5" stroke-dasharray="3 7" />
          <ellipse cx="170" cy="130" rx="130" ry="106" fill="#4F46E5" opacity="0.12" />
          <ellipse cx="170" cy="122" rx="92" ry="72" fill="#818CF8" opacity="0.08" />
          <!-- batiment -->
          <rect x="34" y="198" width="188" height="5" rx="2.5" fill="#312E81" />
          <rect x="64" y="120" width="120" height="78" rx="6" fill="url(#sx-hg-batiment)" />
          <path d="M58 122 124 88 190 122 Z" fill="#4338CA" />
          <circle cx="124" cy="108" r="9" fill="#1E1B4B" stroke="#A5B4FC" stroke-width="1.5" />
          <path d="M124 108V103M124 108l4 2" stroke="#A5B4FC" stroke-width="1.5" stroke-linecap="round" />
          <path d="M124 88V70" stroke="#A5B4FC" stroke-width="2" stroke-linecap="round" />
          <path d="M124 70h15l-4.5 5 4.5 5h-15z" fill="#F59E0B" />
          <rect x="76" y="132" width="18" height="16" rx="2" fill="#C7D2FE" opacity="0.9" />
          <rect x="115" y="132" width="18" height="16" rx="2" fill="#C7D2FE" opacity="0.9" />
          <rect x="154" y="132" width="18" height="16" rx="2" fill="#C7D2FE" opacity="0.9" />
          <rect x="76" y="160" width="18" height="16" rx="2" fill="#A5B4FC" opacity="0.75" />
          <rect x="154" y="160" width="18" height="16" rx="2" fill="#A5B4FC" opacity="0.75" />
          <rect x="113" y="166" width="22" height="32" rx="3" fill="#1E1B4B" stroke="#A5B4FC" stroke-width="1.5" />
          <circle cx="130" cy="182" r="1.6" fill="#A5B4FC" />
          <!-- carte flottante : note -->
          <g transform="translate(206,64)">
            <rect x="0" y="0" width="110" height="58" rx="10" fill="url(#sx-hg-carte)" stroke="#334155" />
            <circle cx="21" cy="29" r="14" fill="#4F46E5" />
            <text x="21" y="33" text-anchor="middle" font-size="11" font-weight="700" fill="#E0E7FF">16,5</text>
            <text x="44" y="21" font-size="9" fill="#94A3B8">Contrôle continu</text>
            <rect x="44" y="28" width="52" height="6" rx="3" fill="#334155" />
            <rect x="44" y="28" width="36" height="6" rx="3" fill="#34D399" />
            <text x="44" y="47" font-size="8" fill="#64748B">Mathématiques — coef. 3</text>
          </g>
          <!-- carte flottante : planning -->
          <g transform="translate(196,152)">
            <rect x="0" y="0" width="112" height="62" rx="10" fill="url(#sx-hg-carte)" stroke="#334155" />
            <rect x="1" y="1" width="110" height="18" rx="9" fill="#3730A3" opacity="0.55" />
            <text x="10" y="14" font-size="9" fill="#C7D2FE">Semaine en cours</text>
            <circle cx="14" cy="34" r="3" fill="#818CF8" />
            <rect x="22" y="31" width="66" height="6" rx="3" fill="#334155" />
            <circle cx="14" cy="50" r="3" fill="#FBBF24" />
            <rect x="22" y="47" width="50" height="6" rx="3" fill="#334155" />
          </g>
          <!-- badge securite -->
          <g transform="translate(66,152)">
            <circle cx="0" cy="0" r="24" fill="none" stroke="#10B981" stroke-width="1.5" stroke-dasharray="3 5" opacity="0.5" />
            <path d="M0 -16 12 -11V-2C12 6 6 12 0 15C-6 12 -12 6 -12 -2V-11Z" fill="#10B981" />
            <path d="M-5 -1l4 4 7-8" stroke="#ECFDF5" stroke-width="2.5" fill="none" stroke-linecap="round" stroke-linejoin="round" />
          </g>
          <!-- connecteurs pointilles -->
          <path d="M186 96c14-4 16 6 20 8" fill="none" stroke="#6366F1" stroke-width="1.5" stroke-dasharray="2 5" stroke-linecap="round" />
          <path d="M186 180c-8 6-14 8-24 4" fill="none" stroke="#6366F1" stroke-width="1.5" stroke-dasharray="2 5" stroke-linecap="round" />
          <!-- etoiles -->
          <path d="M258 34l2.4 5.4 5.4 2.4-5.4 2.4-2.4 5.4-2.4-5.4-5.4-2.4 5.4-2.4z" fill="#FBBF24" opacity="0.9" />
          <path d="M84 52l1.6 3.6 3.6 1.6-3.6 1.6-1.6 3.6-1.6-3.6-3.6-1.6 3.6-1.6z" fill="#A5B4FC" opacity="0.8" />
          <path d="M296 168l1.6 3.6 3.6 1.6-3.6 1.6-1.6 3.6-1.6-3.6-3.6-1.6 3.6-1.6z" fill="#A5B4FC" opacity="0.7" />
        </svg>
      }
      @case ('aucune-donnee') {
        <svg viewBox="0 0 220 170" class="h-auto w-full" role="img" aria-label="Aucune donnée disponible">
          <circle cx="110" cy="84" r="52" fill="none" stroke-width="1.5" stroke-dasharray="3 6" class="stroke-nuit-200 dark:stroke-nuit-700" />
          <ellipse cx="110" cy="142" rx="58" ry="10" class="fill-nuit-100 dark:fill-nuit-800/70" />
          <path d="M64 118V70a6 6 0 0 1 6-6h20l8 10h34a6 6 0 0 1 6 6v38z" class="fill-indigo-100 dark:fill-indigo-900/60" />
          <rect x="88" y="42" width="46" height="58" rx="5" class="fill-white dark:fill-nuit-800 stroke-nuit-200 dark:stroke-nuit-600" stroke-width="2" />
          <rect x="96" y="56" width="30" height="5" rx="2.5" class="fill-indigo-200 dark:fill-indigo-800" />
          <rect x="96" y="67" width="22" height="5" rx="2.5" class="fill-nuit-200 dark:fill-nuit-600" />
          <rect x="96" y="78" width="26" height="5" rx="2.5" class="fill-nuit-200 dark:fill-nuit-600" />
          <path d="M58 118h104a5 5 0 0 1-4.6 7H62.6A5 5 0 0 1 58 118z" class="fill-indigo-500 dark:fill-indigo-500" />
          <path d="M158 46l2.2 5 5 2.2-5 2.2-2.2 5-2.2-5-5-2.2 5-2.2z" class="fill-amber-400" />
          <path d="M62 42l1.4 3.2 3.2 1.4-3.2 1.4-1.4 3.2-1.4-3.2-3.2-1.4 3.2-1.4z" class="fill-indigo-300 dark:fill-indigo-700" />
        </svg>
      }
      @case ('aucun-eleve') {
        <svg viewBox="0 0 220 170" class="h-auto w-full" role="img" aria-label="Aucun élève trouvé">
          <circle cx="110" cy="84" r="52" fill="none" stroke-width="1.5" stroke-dasharray="3 6" class="stroke-nuit-200 dark:stroke-nuit-700" />
          <ellipse cx="110" cy="142" rx="58" ry="10" class="fill-nuit-100 dark:fill-nuit-800/70" />
          <circle cx="82" cy="76" r="15" class="fill-indigo-200 dark:fill-indigo-800" />
          <path d="M62 122v-8a20 20 0 0 1 20-20h6a20 20 0 0 1 12 4" class="fill-none" />
          <path d="M62 122a4 4 0 0 1-4-4v-4a20 20 0 0 1 20-20h8a20 20 0 0 1 11.3 3.5" fill="none" />
          <path d="M62 118a16 16 0 0 1 16-16h10a16 16 0 0 1 12.6 6.2l-6 21.8H66a4 4 0 0 1-4-4z" class="fill-indigo-300 dark:fill-indigo-700" />
          <circle cx="134" cy="90" r="21" class="fill-none stroke-indigo-500 dark:stroke-indigo-400" stroke-width="3.5" />
          <path d="M100 90a34 34 0 0 1 12-24" fill="none" stroke-width="3.5" stroke-linecap="round" class="stroke-indigo-500 dark:stroke-indigo-400" opacity="0" />
          <path d="M149.5 105.5 162 118" stroke-width="5" stroke-linecap="round" class="stroke-indigo-500 dark:stroke-indigo-400" />
          <path d="M124 82a12 12 0 0 1 8-5" fill="none" stroke-width="2.5" stroke-linecap="round" class="stroke-white/70 dark:stroke-white/40" />
          <path d="M166 48l2 4.6 4.6 2-4.6 2-2 4.6-2-4.6-4.6-2 4.6-2z" class="fill-amber-400" />
        </svg>
      }
      @case ('aucun-message') {
        <svg viewBox="0 0 220 170" class="h-auto w-full" role="img" aria-label="Boîte de réception vide">
          <circle cx="110" cy="84" r="52" fill="none" stroke-width="1.5" stroke-dasharray="3 6" class="stroke-nuit-200 dark:stroke-nuit-700" />
          <ellipse cx="110" cy="142" rx="58" ry="10" class="fill-nuit-100 dark:fill-nuit-800/70" />
          <rect x="62" y="66" width="88" height="58" rx="9" class="fill-white dark:fill-nuit-800 stroke-nuit-200 dark:stroke-nuit-600" stroke-width="2" />
          <path d="M64 74l40.6 25.4a10 10 0 0 0 10.8 0L156 74" fill="none" stroke-width="3" stroke-linecap="round" class="stroke-indigo-500 dark:stroke-indigo-400" />
          <circle cx="148" cy="52" r="16" class="fill-amber-100 dark:fill-amber-900/50 stroke-amber-400 dark:stroke-amber-500" stroke-width="2" />
          <path d="M148 44a7 7 0 0 1 7 7c0 5 2 6 2 6h-18s2-1 2-6a7 7 0 0 1 7-7" fill="none" stroke-width="2" stroke-linecap="round" class="stroke-amber-500 dark:stroke-amber-400" />
          <circle cx="156" cy="40" r="5" class="fill-rose-500" />
          <path d="M52 54l1.6 3.6 3.6 1.6-3.6 1.6-1.6 3.6-1.6-3.6-3.6-1.6 3.6-1.6z" class="fill-indigo-300 dark:fill-indigo-700" />
        </svg>
      }
      @case ('aucune-note') {
        <svg viewBox="0 0 220 170" class="h-auto w-full" role="img" aria-label="Aucune note enregistrée">
          <circle cx="110" cy="84" r="52" fill="none" stroke-width="1.5" stroke-dasharray="3 6" class="stroke-nuit-200 dark:stroke-nuit-700" />
          <ellipse cx="110" cy="142" rx="58" ry="10" class="fill-nuit-100 dark:fill-nuit-800/70" />
          <rect x="72" y="46" width="68" height="84" rx="7" class="fill-indigo-100 dark:fill-indigo-900/60" />
          <rect x="94" y="40" width="24" height="12" rx="4" class="fill-indigo-500 dark:fill-indigo-500" />
          <rect x="84" y="104" width="12" height="16" rx="3" class="fill-indigo-300 dark:fill-indigo-700" />
          <rect x="100" y="92" width="12" height="28" rx="3" class="fill-indigo-400 dark:fill-indigo-500" />
          <rect x="116" y="78" width="12" height="42" rx="3" class="fill-indigo-600 dark:fill-indigo-400" />
          <circle cx="148" cy="108" r="16" class="fill-emerald-100 dark:fill-emerald-900/50 stroke-emerald-500 dark:stroke-emerald-400" stroke-width="2.5" />
          <path d="M141 108l5 5 9-10" fill="none" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round" class="stroke-emerald-600 dark:stroke-emerald-400" />
          <path d="M158 56l1.8 4.2 4.2 1.8-4.2 1.8-1.8 4.2-1.8-4.2-4.2-1.8 4.2-1.8z" class="fill-amber-400" />
        </svg>
      }
      @case ('aucun-cours') {
        <svg viewBox="0 0 220 170" class="h-auto w-full" role="img" aria-label="Aucun cours planifié">
          <circle cx="110" cy="84" r="52" fill="none" stroke-width="1.5" stroke-dasharray="3 6" class="stroke-nuit-200 dark:stroke-nuit-700" />
          <ellipse cx="110" cy="142" rx="58" ry="10" class="fill-nuit-100 dark:fill-nuit-800/70" />
          <rect x="62" y="52" width="84" height="74" rx="8" class="fill-white dark:fill-nuit-800 stroke-nuit-200 dark:stroke-nuit-600" stroke-width="2" />
          <path d="M62 60a8 8 0 0 1 8-8h68a8 8 0 0 1 8 8v10H62z" class="fill-indigo-500 dark:fill-indigo-500" />
          <rect x="76" y="44" width="5" height="12" rx="2.5" class="fill-indigo-700 dark:fill-indigo-300" />
          <rect x="126" y="44" width="5" height="12" rx="2.5" class="fill-indigo-700 dark:fill-indigo-300" />
          <circle cx="80" cy="84" r="3" class="fill-nuit-200 dark:fill-nuit-600" />
          <circle cx="96" cy="84" r="3" class="fill-indigo-400 dark:fill-indigo-500" />
          <circle cx="112" cy="84" r="3" class="fill-nuit-200 dark:fill-nuit-600" />
          <circle cx="80" cy="100" r="3" class="fill-nuit-200 dark:fill-nuit-600" />
          <circle cx="96" cy="100" r="3" class="fill-nuit-200 dark:fill-nuit-600" />
          <circle cx="148" cy="112" r="22" class="fill-white dark:fill-nuit-800 stroke-indigo-500 dark:stroke-indigo-400" stroke-width="3" />
          <path d="M148 100v12l8 5" fill="none" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round" class="stroke-indigo-500 dark:stroke-indigo-400" />
          <path d="M52 58l1.6 3.6 3.6 1.6-3.6 1.6-1.6 3.6-1.6-3.6-3.6-1.6 3.6-1.6z" class="fill-indigo-300 dark:fill-indigo-700" />
        </svg>
      }
      @case ('introuvable') {
        <svg viewBox="0 0 260 200" class="h-auto w-full" role="img" aria-label="Page introuvable">
          <ellipse cx="130" cy="168" rx="72" ry="11" class="fill-nuit-100 dark:fill-nuit-800/70" />
          <circle cx="130" cy="96" r="62" fill="none" stroke-width="1.5" stroke-dasharray="3 6" class="stroke-nuit-200 dark:stroke-nuit-700" />
          <g transform="rotate(-5 118 112)">
            <rect x="48" y="72" width="140" height="80" rx="8" class="fill-white dark:fill-nuit-800 stroke-nuit-200 dark:stroke-nuit-600" stroke-width="2" />
            <path d="M94 72v80M142 72v80" class="stroke-nuit-100 dark:stroke-nuit-700" stroke-width="2" stroke-dasharray="4 4" />
            <path d="M60 128c14-18 20 6 32-10s18 8 30-6" fill="none" stroke-width="2.5" stroke-linecap="round" class="stroke-indigo-400 dark:stroke-indigo-500" stroke-dasharray="1 7" />
          </g>
          <g transform="translate(172 84)">
            <path d="M0 -26c-11 0-19 8-19 18 0 13 19 32 19 32s19-19 19-32c0-10-8-18-19-18z" class="fill-rose-500" />
            <circle cx="0" cy="-9" r="7" class="fill-white" />
          </g>
          <circle cx="96" cy="86" r="24" class="fill-white/40 dark:fill-nuit-900/40 stroke-indigo-500 dark:stroke-indigo-400" stroke-width="3.5" />
          <path d="M112 104l18 18" stroke-width="5" stroke-linecap="round" class="stroke-indigo-500 dark:stroke-indigo-400" />
          <path d="M204 52l2.4 5.4 5.4 2.4-5.4 2.4-2.4 5.4-2.4-5.4-5.4-2.4 5.4-2.4z" class="fill-amber-400" />
          <path d="M44 46l1.6 3.6 3.6 1.6-3.6 1.6-1.6 3.6-1.6-3.6-3.6-1.6 3.6-1.6z" class="fill-indigo-300 dark:fill-indigo-700" />
        </svg>
      }
      @case ('acces-refuse') {
        <svg viewBox="0 0 260 200" class="h-auto w-full" role="img" aria-label="Accès refusé">
          <ellipse cx="130" cy="168" rx="72" ry="11" class="fill-nuit-100 dark:fill-nuit-800/70" />
          <circle cx="130" cy="96" r="62" fill="none" stroke-width="1.5" stroke-dasharray="3 6" class="stroke-nuit-200 dark:stroke-nuit-700" />
          <rect x="34" y="58" width="10" height="104" rx="5" class="fill-nuit-200 dark:fill-nuit-700" />
          <rect x="56" y="70" width="10" height="92" rx="5" class="fill-nuit-300/70 dark:fill-nuit-700/80" />
          <rect x="216" y="58" width="10" height="104" rx="5" class="fill-nuit-200 dark:fill-nuit-700" />
          <rect x="194" y="70" width="10" height="92" rx="5" class="fill-nuit-300/70 dark:fill-nuit-700/80" />
          <path d="M130 42l44 16v34c0 30-22 50-44 58-22-8-44-28-44-58V58z" class="fill-indigo-100 dark:fill-indigo-900/60 stroke-indigo-500 dark:stroke-indigo-400" stroke-width="3" />
          <circle cx="130" cy="92" r="11" class="fill-indigo-600 dark:fill-indigo-300" />
          <path d="M130 98l-7 22h14z" class="fill-indigo-600 dark:fill-indigo-300" />
          <g transform="translate(178 140)">
            <circle cx="0" cy="0" r="20" class="fill-amber-100 dark:fill-amber-900/50 stroke-amber-400 dark:stroke-amber-500" stroke-width="2.5" />
            <rect x="-8" y="-3" width="16" height="12" rx="3" class="fill-amber-500 dark:fill-amber-500" />
            <path d="M-4 -3v-4a4 4 0 0 1 8 0v4" fill="none" stroke-width="2.5" class="stroke-amber-500 dark:stroke-amber-500" />
          </g>
          <path d="M56 40l1.8 4.2 4.2 1.8-4.2 1.8-1.8 4.2-1.8-4.2-4.2-1.8 4.2-1.8z" class="fill-indigo-300 dark:fill-indigo-700" />
        </svg>
      }
    }
  `,
})
export class IllustrationComponent {
  /** Nom de la scene a afficher. */
  readonly nom = input.required<NomIllustration>();
}
