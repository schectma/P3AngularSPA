import { Component, inject, OnInit, signal, computed } from '@angular/core';
import { NavigationEnd, RouterOutlet, Router } from '@angular/router';
import { toSignal } from '@angular/core/rxjs-interop';
import { filter, map } from 'rxjs';
import { SideBar } from './shared/side-bar/side-bar';
import { CartButton } from './shared/cart-button/cart-button';

import { ListingApiService } from './core/services/listing-api-service';

const ROUTES_WITHOUT_NAV = ['/login'];

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, SideBar, CartButton],
  templateUrl: './app.html',
  styleUrl: './app.css'
})
export class App {
  private readonly apiService = inject(ListingApiService);
  protected readonly title = signal('p3ngSPA');
  private readonly router = inject(Router); 


  private readonly currentUrl = toSignal(
    this.router.events.pipe(
      filter((event): event is NavigationEnd  => event instanceof NavigationEnd), 
      map((event) => event.urlAfterRedirects),
      
    ), 
    {  initialValue: null },
  );

  protected readonly showNav = computed(() => {
    const url = this.currentUrl();
    return url !== null && !ROUTES_WITHOUT_NAV.some((route) => url.startsWith(route));
  });

  protected readonly isSidebarCollapsed = signal(false);

  protected toggleSidebar() {
      this.isSidebarCollapsed.update(value => !value);
  }
  // ngOnInit(): void {
  //   this.apiService.getCategories().subscribe({
  //     next: categories => console.log('Categories API response:', categories),
  //     error: error => console.error('Failed to fetch categories:', error),
  //   });
  // }
}
