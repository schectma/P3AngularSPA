import { Component, computed, inject, input } from '@angular/core';
import { ListingSummary } from '../../../../core/models/listing.model';
import { ListingApiService } from '../../../../core/services/listing-api-service';
import { RouterLink } from '@angular/router';
import { CommonModule } from '@angular/common';

@Component({
  imports: [CommonModule, RouterLink],
  selector: 'app-listing-card',
  styleUrl: './listing-card.css',
  templateUrl: './listing-card.html',
})
export class ListingCard {
  private readonly api = inject(ListingApiService);

  readonly listing = input.required<ListingSummary>();
  

  readonly imageUrl = computed(() => {
      return this.api.resolveAssetUrl(this.listing().imageUrl)
    }
  );

  readonly formattedCondition = computed(() =>
    this.listing().condition.replace('_', ' ')
  );
}