import { Routes } from '@angular/router';

export const routes: Routes = [
    { path: ':slug', loadComponent: () => import('./convidado/convidado').then(m => m.Convidado) },
    { path: ':slug/admin', loadComponent: () => import('./admin/admin').then(m => m.Admin) },
];
