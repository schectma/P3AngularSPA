import { CommonModule } from '@angular/common';
import { Component, computed, input, output } from '@angular/core';

import { ReviewResponse } from '../../../../core/models/review.model';

@Component({
  imports: [CommonModule],
  selector: 'app-review',
  styleUrl: './review.css',
  templateUrl: './review.html',
})
export class Review {
  readonly review = input.required<ReviewResponse>();
  readonly canDelete = input(false);
  readonly deleting = input(false);
  readonly deleteRequested = output<number>();

  readonly stars = computed(() => '★'.repeat(this.review().rating));
  readonly emptyStars = computed(() => '★'.repeat(5 - this.review().rating));
}
