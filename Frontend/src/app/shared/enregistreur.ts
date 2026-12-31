import { Component, OnDestroy, input, output, signal } from '@angular/core';

export interface SonPret { son: Blob; dureeSec: number }

// Enregistre la voix avec le micro, ou prend un fichier audio. Donne le son et sa durée à la page.
@Component({
  selector: 'app-enregistreur',
  template: `
    <div class="ligne">
      @if (enregistre()) {
        <button class="btn danger" type="button" (click)="arreter()">Arrêter ({{ secondes() }} s / {{ max() }} s)</button>
      } @else {
        <button class="btn" type="button" (click)="demarrer()">Parler au micro</button>
        <label class="btn secondaire">
          Choisir un fichier
          <input type="file" accept="audio/webm,audio/ogg,audio/wav,audio/mpeg" hidden (change)="fichier($event)" />
        </label>
      }
    </div>
    @if (probleme()) { <p class="alerte erreur">{{ probleme() }}</p> }
    @if (pret(); as p) {
      <p><audio controls [src]="ecoute()"></audio></p>
      @if (p.dureeSec < min) {
        <p class="alerte erreur">Trop court ({{ p.dureeSec }} s) : parle au moins {{ min }} secondes pour avoir une note juste.</p>
      } @else {
        <button class="btn" type="button" (click)="envoyer.emit(p)" [disabled]="occupe()">Envoyer ({{ p.dureeSec }} s)</button>
      }
    }
  `,
})
export class Enregistreur implements OnDestroy {
  readonly max = input(60);
  // en dessous, MS-IA refuse de noter
  readonly min = 10;
  readonly occupe = input(false);
  readonly envoyer = output<SonPret>();

  protected readonly enregistre = signal(false);
  protected readonly secondes = signal(0);
  protected readonly pret = signal<SonPret | null>(null);
  protected readonly ecoute = signal('');
  protected readonly probleme = signal<string | null>(null);
  private micro?: MediaRecorder;
  private horloge?: ReturnType<typeof setInterval>;

  async demarrer(): Promise<void> {
    this.probleme.set(null);
    this.pret.set(null);
    const type = ['audio/webm', 'audio/ogg'].find((t) => MediaRecorder.isTypeSupported(t));
    if (!type) {
      this.probleme.set('Ce navigateur ne sait pas enregistrer en webm : choisis un fichier, ou utilise Chrome.');
      return;
    }
    try {
      const flux = await navigator.mediaDevices.getUserMedia({ audio: true });
      const morceaux: Blob[] = [];
      const debut = Date.now();
      this.micro = new MediaRecorder(flux, { mimeType: type });
      this.micro.ondataavailable = (e) => morceaux.push(e.data);
      this.micro.onstop = () => {
        flux.getTracks().forEach((piste) => piste.stop());
        const duree = Math.min(this.max(), Math.max(1, Math.round((Date.now() - debut) / 1000)));
        this.garder(new Blob(morceaux, { type }), duree);
      };
      this.micro.start();
      this.secondes.set(0);
      this.enregistre.set(true);
      this.horloge = setInterval(() => {
        this.secondes.update((s) => s + 1);
        if (this.secondes() >= this.max()) this.arreter();
      }, 1000);
    } catch {
      this.probleme.set('Micro refusé ou absent. Autorise le micro dans le navigateur, ou choisis un fichier.');
    }
  }

  arreter(): void {
    clearInterval(this.horloge);
    this.enregistre.set(false);
    if (this.micro?.state === 'recording') this.micro.stop();
  }

  async fichier(evenement: Event): Promise<void> {
    const champ = evenement.target as HTMLInputElement;
    const son = champ.files?.[0];
    champ.value = '';
    if (!son) return;
    this.probleme.set(null);
    this.pret.set(null);
    try {
      const contexte = new AudioContext();
      const { duration } = await contexte.decodeAudioData(await son.arrayBuffer());
      void contexte.close();
      if (duration > this.max()) {
        this.probleme.set(`Ce fichier dure ${Math.round(duration)} s, le maximum est ${this.max()} s.`);
        return;
      }
      this.garder(son, Math.max(1, Math.round(duration)));
    } catch {
      this.probleme.set("Ce fichier n'est pas un son lisible.");
    }
  }

  private garder(son: Blob, dureeSec: number): void {
    URL.revokeObjectURL(this.ecoute());
    this.ecoute.set(URL.createObjectURL(son));
    this.pret.set({ son, dureeSec });
  }

  ngOnDestroy(): void {
    this.arreter();
    URL.revokeObjectURL(this.ecoute());
  }
}
