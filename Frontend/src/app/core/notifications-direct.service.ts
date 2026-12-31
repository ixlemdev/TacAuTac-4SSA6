import { Injectable, inject, signal } from '@angular/core';
import { environment } from '../../environments/environment';
import { ApiService } from './api.service';
import { Notification } from './modeles';
import { SessionService } from './session.service';

// Notifications en direct : MS6 garde la connexion ouverte et y écrit dès qu'il y a du nouveau (Server-Sent Events).
@Injectable({ providedIn: 'root' })
export class NotificationsDirectService {
  private readonly api = inject(ApiService);
  private readonly session = inject(SessionService);

  readonly nonLues = signal(0);
  readonly derniere = signal<Notification | null>(null);

  actualiser(): void {
    this.api.compteur().subscribe({ next: (n) => this.nonLues.set(n), error: () => {} });
  }

  async ecouter(): Promise<void> {
    if (environment.modeDev) return;
    this.actualiser();
    // EventSource ne sait pas envoyer de jeton : on lit le flux avec fetch
    while (true) {
      // page quittée ou rechargée : fermer le flux, sinon il occupe une des 6 connexions que le navigateur accorde à la Gateway
      const arret = new AbortController();
      const fermer = () => arret.abort();
      window.addEventListener('pagehide', fermer, { once: true });
      try {
        const reponse = await fetch(`${environment.apiUrl}/api/notifications/flux`, {
          signal: arret.signal,
          headers: { Authorization: `Bearer ${await this.session.jeton()}`, Accept: 'text/event-stream' },
        });
        if (reponse.ok && reponse.body) await this.lire(reponse.body);
      } catch {
        /* MS6 arrêté : nouvel essai plus bas */
      }
      window.removeEventListener('pagehide', fermer);
      await new Promise((r) => setTimeout(r, 5000));
      this.actualiser();
    }
  }

  private async lire(flux: ReadableStream<Uint8Array>): Promise<void> {
    const lecteur = flux.pipeThrough(new TextDecoderStream() as ReadableWritablePair<string, Uint8Array>).getReader();
    let recu = '';
    while (true) {
      const { value, done } = await lecteur.read();
      if (done) return;
      recu += value;
      // un message se termine par une ligne vide
      const messages = recu.split('\n\n');
      recu = messages.pop()!;
      for (const message of messages) {
        const donnees = message.split('\n').filter((l) => l.startsWith('data:')).map((l) => l.slice(5)).join('');
        if (!donnees) continue;
        this.derniere.set(JSON.parse(donnees) as Notification);
        this.actualiser();
      }
    }
  }
}
