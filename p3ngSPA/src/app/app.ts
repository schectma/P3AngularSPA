import { Component, inject, OnInit, signal } from '@angular/core';
import { RouterOutlet } from '@angular/router';

import { ListingApiService } from './core/services/listing-api-service';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet],
  templateUrl: './app.html',
  styleUrl: './app.css'
})
export class App implements OnInit {
  private readonly apiService = inject(ListingApiService);
  protected readonly title = signal('p3ngSPA');

  ngOnInit(): void {
    this.apiService.getCategories().subscribe({
      next: categories => console.log('Categories API response:', categories),
      error: error => console.error('Failed to fetch categories:', error),
    });
  }
}
