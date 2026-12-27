import { Routes } from '@angular/router';

export const routes: Routes = [
    { path: 'listings', loadComponent: () => import('./features/listings/listings').then(m => m.Listings) },
    { path: 'create-listing', loadComponent: () => import('./features/create-listing/create-listing').then(m => m.CreateListing) },
];
