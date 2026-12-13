import { Component, inject } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { ToastService } from './core/toast.service';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet],
  template: `
    <router-outlet />
    <div class="fixed bottom-4 right-4 z-50 flex flex-col gap-2">
      @for (t of toasts.toasts(); track t.id) {
        <div
          class="min-w-64 rounded-carte px-4 py-3 text-sm shadow-surelevation transition duration-rapide"
          [class.bg-emerald-600]="t.type === 'succes'"
          [class.bg-rose-600]="t.type === 'erreur'"
          [class.bg-nuit-700]="t.type === 'info'"
          [class.text-white]="true"
        >
          {{ t.message }}
        </div>
      }
    </div>
  `,
})
export class AppComponent {
  readonly toasts = inject(ToastService);
}
