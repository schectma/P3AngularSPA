import { Routes } from '@angular/router';
import { authGuard, adminGuard } from './core/guards/auth-guard';

export const routes: Routes = [
    { path: '', pathMatch: 'full', redirectTo: 'home' },
    { path: 'login', loadComponent: () => import('./features/auth/auth').then(m => m.Auth) },
    { path: 'home', loadComponent: () => import('./features/home/home').then(m => m.Home) },
    { path: 'listings', loadComponent: () => import('./features/listings/listings').then(m => m.Listings)},
    { path: 'listings/:id', loadComponent: () => import('./features/listing-detail/listing-detail').then(m => m.ListingDetail)},
    {
    path: '',
    canActivate: [authGuard],
    children: [
      { path: 'create-listing', loadComponent: () => import('./features/create-listing/create-listing').then(m => m.CreateListing)},
      { path: 'checkout', loadComponent: () => import('./features/checkout/checkout').then(m => m.Checkout)},
      { path: 'cart', loadComponent: () => import('./features/cart/cart').then(m => m.Cart)},
      { path: 'account', loadComponent: () => import('./features/user-details/user-details').then(m => m.UserDetails)},
      
        ],
    },
    {
    path: '',
    canActivate: [adminGuard],
    children: [
      { path: 'catalog', loadComponent: () => import('./features/admin/catalog/catalog').then(m => m.Catalog)},
        ],
    },
    {
      path: 'admin/orders',
      canActivate: [authGuard, adminGuard],
      loadComponent: () =>
        import('./features/admin-orders/admin-orders')
          .then(m => m.AdminOrders),
    },
    {
      path: 'favorites',
      loadComponent: () =>
        import('./features/favorites/favorites')
          .then(m => m.Favorites)
    },
    { path: '**', redirectTo: 'home' },
];
