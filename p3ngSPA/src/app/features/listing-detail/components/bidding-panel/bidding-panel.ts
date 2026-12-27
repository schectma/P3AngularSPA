import { Component, computed, effect, inject, input, output, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { finalize } from 'rxjs';
import { ListingSummary, BidRequest } from '../../../../core/models/listing.model';
import { ListingApiService } from '../../../../core/services/listing-api-service';
import { CommonModule } from '@angular/common';

@Component({
  imports: [CommonModule, ReactiveFormsModule],
  selector: 'app-bidding-panel',
  styleUrl: './bidding-panel.css',
  templateUrl: './bidding-panel.html',
})
export class BiddingPanel {
  private readonly api = inject(ListingApiService);
  private readonly fb = inject(FormBuilder);

  readonly listingId = input.required<number>();
  readonly currentPrice = input.required<number>();
  readonly active = input<boolean>(true);
  readonly currentUserId = input<number>(1);

  readonly bidPlaced = output<ListingSummary>();
  readonly closed = output<void>();

  readonly submitting = signal(false);
  readonly errorMessage = signal<string | null>(null);

  readonly minimumNextBid = computed(() =>
    Number((this.currentPrice() + 0.01).toFixed(2))
  );

  readonly bidForm = this.fb.nonNullable.group({
    price: [1, [Validators.required]],
  });

  constructor() {
    console.log(this.currentUserId());
    effect(() => {
      const minBid = Number((this.currentPrice() + 1).toFixed(2));
      this.bidForm.controls.price.setValue(minBid, { emitEvent: false });
      this.errorMessage.set(null);
    });
  }

  onSubmit(): void {
    if (!this.active() || this.submitting()) {
      return;
    }

    this.errorMessage.set(null);
    const price = Number(this.bidForm.controls.price.value);
    const current = this.currentPrice();

    if (!Number.isFinite(price) || price <= current) {
      this.errorMessage.set(`Bid must be higher than $${current.toFixed(2)}.`);
      return;
    }

    const payload: BidRequest = {
      userId: this.currentUserId(),
      amount: price,
    };

    this.submitting.set(true);

    this.api
      .placeBid(this.listingId(), payload)
      .pipe(finalize(() => this.submitting.set(false)))
      .subscribe({
        next: (updatedSummary) => {
          this.bidPlaced.emit(updatedSummary);
        },
        error: (err) => {
          this.errorMessage.set(
            err?.error ?? 'Could not place bid. Try a higher amount.'
          );
        },
      });
  }
}