import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { vi } from 'vitest';

import { FavoriteApiService } from '../../core/services/favorite-api-service';
import { Favorites } from './favorites';

describe('Favorites', () => {
  const api = {
    getFavorites: vi.fn(),
    removeFavorite: vi.fn()
  };

  beforeEach(() => {
    vi.resetAllMocks();

    api.getFavorites.mockReturnValue(of({
      favorites: [
        { listingId: 12, title: 'Game Boy', currentPrice: 49.99 }
      ]
    }));

    api.removeFavorite.mockReturnValue(of(undefined));

    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        { provide: FavoriteApiService, useValue: api }
      ]
    });
  });

  it('loads and displays favorites', async () => {
    const fixture = TestBed.createComponent(Favorites);

    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    const page: HTMLElement = fixture.nativeElement;

    expect(api.getFavorites).toHaveBeenCalled();
    expect(page.textContent).toContain('Game Boy');
    expect(page.textContent).toContain('$49.99');
    expect(page.querySelector('a[href="/listings/12"]')).not.toBeNull();
  });

  it('removes a favorite', async () => {
    const fixture = TestBed.createComponent(Favorites);

    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    const button: HTMLButtonElement =
      fixture.nativeElement.querySelector('button');
    
    expect(button).not.toBeNull();

    button.click();

    await fixture.whenStable();
    fixture.detectChanges();

    expect(api.removeFavorite).toHaveBeenCalledWith(12);
    expect(fixture.nativeElement.textContent)
      .toContain("You haven't saved any listings yet.");
  });
});