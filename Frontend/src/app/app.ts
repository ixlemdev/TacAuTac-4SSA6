import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { environment } from '../environments/environment';
import { UtilisateurDevBar } from './shared/utilisateur-dev-bar';
import { UtilisateurDevService } from './core/utilisateur-dev.service';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, UtilisateurDevBar],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  protected readonly modeDev = environment.modeDev;
  protected readonly utilisateurs = inject(UtilisateurDevService);
}
