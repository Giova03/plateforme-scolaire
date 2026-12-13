import { describe, expect, it } from 'vitest';
import { ToastService } from './toast.service';

describe('ToastService', () => {
  it('pousse une notification de succes', () => {
    const toasts = new ToastService();
    toasts.succes('Note enregistrée.');
    expect(toasts.toasts().length).toBe(1);
    expect(toasts.toasts()[0].type).toBe('succes');
    expect(toasts.toasts()[0].message).toBe('Note enregistrée.');
  });

  it('pousse une erreur avec son type', () => {
    const toasts = new ToastService();
    toasts.erreur('Periode close, saisie impossible.');
    expect(toasts.toasts()[0].type).toBe('erreur');
  });

  it('empile plusieurs notifications', () => {
    const toasts = new ToastService();
    toasts.info('Premiere');
    toasts.succes('Deuxieme');
    expect(toasts.toasts().length).toBe(2);
  });

  it('ferme une notification par son identifiant', () => {
    const toasts = new ToastService();
    toasts.info('A fermer');
    const id = toasts.toasts()[0].id;
    toasts.fermer(id);
    expect(toasts.toasts().length).toBe(0);
  });

  it('garde les autres notifications ouvertes apres une fermeture', () => {
    const toasts = new ToastService();
    toasts.info('Une');
    toasts.info('Deux');
    const id = toasts.toasts()[0].id;
    toasts.fermer(id);
    expect(toasts.toasts().length).toBe(1);
    expect(toasts.toasts()[0].message).toBe('Deux');
  });
});
