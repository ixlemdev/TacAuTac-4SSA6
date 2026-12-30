import { Component, DestroyRef, Directive, inject, input, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Observable } from 'rxjs';
import { messageErreur } from '../core/message-erreur';

// Ce que toutes les pages font : appeler une API, puis afficher le résultat ou l'erreur.
@Directive()
export abstract class PageBase {
  private readonly destruction = inject(DestroyRef);
  protected readonly enCours = signal(false);
  protected readonly erreur = signal<string | null>(null);
  protected readonly succes = signal<string | null>(null);

  protected faire<T>(appel: Observable<T>, suite: (reponse: T) => void = () => {}, message?: string): void {
    this.enCours.set(true);
    this.erreur.set(null);
    // si on quitte la page, on arrête d'attendre la réponse
    appel.pipe(takeUntilDestroyed(this.destruction)).subscribe({
      next: (reponse) => {
        this.enCours.set(false);
        if (message) this.succes.set(message);
        suite(reponse);
      },
      error: (e) => {
        this.enCours.set(false);
        this.succes.set(null);
        this.erreur.set(messageErreur(e));
      },
    });
  }
}

@Component({
  selector: 'app-messages',
  template: `
    @if (erreur()) { <div class="alerte erreur">{{ erreur() }}</div> }
    @if (succes()) { <div class="alerte succes">{{ succes() }}</div> }
  `,
})
export class Messages {
  readonly erreur = input<string | null>(null);
  readonly succes = input<string | null>(null);
}
