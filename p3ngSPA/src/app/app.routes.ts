import { Routes } from '@angular/router';
import { authGuard, adminGuard } from './core/guards/auth-guard';

export const routes: Routes = [
    { path: '', pathMatch: 'full', redirectTo: 'home' },
    { path: 'login', loadComponent: () => import('./features/auth/auth').then(m => m.Auth) },
    { path: 'home', loadComponent: () => import('./features/home/home').then(m => m.Home) },
    { path: 'listings', loadComponent: () => import('./features/listings/listings').then(m => m.Listings) },
    { path: 'create-listing', loadComponent: () => import('./features/create-listing/create-listing').then(m => m.CreateListing) },
    { path: 'listings/:id', loadComponent: () => import('./features/listing-detail/listing-detail').then(m => m.ListingDetail)},
    {
    path: '',
    canActivate: [authGuard],
    children: [
      { path: 'listings', loadComponent: () => import('./features/listings/listings').then(m => m.Listings)},
      { path: 'create-listing', loadComponent: () => import('./features/create-listing/create-listing').then(m => m.CreateListing)},
        ],
    },
    { path: '**', redirectTo: 'home' },
];
