import { CommonModule } from '@angular/common';
import { Component, computed, effect, inject, OnDestroy, signal } from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { finalize, switchMap } from 'rxjs';

import { ListingCondition, ListingRequest, SaleType } from '../../core/models/listing.model';
import { Product } from '../../core/models/product.model';
import { AuthService } from '../../core/services/auth-service';
import { ListingApiService } from '../../core/services/listing-api-service';

@Component({
  imports: [CommonModule, ReactiveFormsModule],
  selector: 'app-create-listing',
  styleUrl: './create-listing.css',
  templateUrl: './create-listing.html',
})
export class CreateListing implements OnDestroy {
  private readonly api = inject(ListingApiService);
  private readonly auth = inject(AuthService);
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);

  private readonly queryParams = toSignal(this.route.queryParamMap, {
    initialValue: this.route.snapshot.queryParamMap,
  });

  readonly editId = computed<number | null>(() => {
    const raw = this.queryParams().get('edit');
    if (!raw) return null;
    const parsed = Number(raw);
    return Number.isFinite(parsed) && parsed > 0 ? parsed : null;
  });

  readonly isEditMode = computed(() => this.editId() !== null);

  readonly sellerName = computed(() => this.auth.currentUser()?.displayname ?? 'Seller');

  readonly products = toSignal(this.api.getProducts(), { initialValue: [] as Product[] });
  readonly loadingListing = signal(false);
  readonly submitting = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly selectedFile = signal<File | null>(null);
  readonly localPreviewUrl = signal<string | null>(null);

  readonly conditions: { value: ListingCondition; label: string; hint: string }[] = [
    { value: 'new', label: 'New', hint: 'Sealed, never opened' },
    { value: 'open_box', label: 'Open Box', hint: 'Unused, box opened' },
    { value: 'refurbished', label: 'Refurbished', hint: 'Restored & tested' },
    { value: 'used', label: 'Used', hint: 'Previously owned' },
  ];

  readonly saleTypes: { value: SaleType; label: string; hint: string }[] = [
    { value: 'fixed', label: 'Buy It Now', hint: 'Fixed price' },
    { value: 'auction', label: 'Auction', hint: 'Timed bidding' },
  ];

  readonly form = this.fb.nonNullable.group({
    productId: [0, [Validators.required, Validators.min(1)]],
    name: ['', [Validators.required, Validators.minLength(3), Validators.maxLength(140)]],
    description: [''],
    price: [0.01, [Validators.required, Validators.min(0.01)]],
    stockQuantity: [1, [Validators.required, Validators.min(1)]],
    imageUrl: [''],
    condition: ['used' as ListingCondition, Validators.required],
    saleType: ['fixed' as SaleType, Validators.required],
    auctionEndsAt: [''],
  });

  readonly selectedSaleType = toSignal(this.form.controls.saleType.valueChanges, {
    initialValue: this.form.controls.saleType.value,
  });

  readonly previewValues = toSignal(this.form.valueChanges, {
    initialValue: this.form.getRawValue(),
  });

  readonly isAuction = computed(() => this.selectedSaleType() === 'auction');

  readonly effectivePreviewImage = computed(() => {
    if (this.localPreviewUrl()) return this.localPreviewUrl();
    const rawUrl = this.previewValues().imageUrl?.trim();
    return rawUrl ? this.api.resolveAssetUrl(rawUrl) : null;
  });

  readonly selectedProduct = computed(() => {
    const id = Number(this.previewValues().productId ?? 0);
    return this.products().find((p) => p.id === id) ?? null;
  });

  constructor() {
    this.form.controls.saleType.valueChanges
      .pipe(takeUntilDestroyed())
      .subscribe((saleType) => {
        const ctrl = this.form.controls.auctionEndsAt;
        if (saleType === 'auction') {
          ctrl.setValidators([Validators.required]);
        } else {
          ctrl.clearValidators();
          ctrl.setValue('');
        }
        ctrl.updateValueAndValidity();
      });

    effect((onCleanup) => {
      const id = this.editId();
      if (id === null) {
        this.loadingListing.set(false);
        return;
      }

      this.errorMessage.set(null);
      this.loadingListing.set(true);

      const sub = this.api.getListing(id).subscribe({
        next: (listing) => {
          const currentUser = this.auth.currentUser();
          if (currentUser && currentUser.id !== listing.seller.id) {
            this.errorMessage.set('You can only edit listings you created.');
            this.loadingListing.set(false);
            return;
          }

          this.form.patchValue({
            productId: listing.product.id,
            name: listing.name,
            description: listing.description ?? '',
            price: listing.price,
            stockQuantity: listing.stockQuantity,
            imageUrl: listing.imageUrl ?? '',
            condition: listing.condition,
            saleType: listing.saleType,
            auctionEndsAt: toDateTimeLocal(listing.auctionEndsAt),
          });
          this.loadingListing.set(false);
        },
        error: (err) => {
          this.errorMessage.set(
            typeof err?.error === 'string'
              ? err.error
              : err?.error?.error?.message ?? 'Could not load listing for editing.'
          );
          this.loadingListing.set(false);
        },
      });

      onCleanup(() => sub.unsubscribe());
    });
  }

  onFileSelected(event: Event): void {
    const inputEl = event.target as HTMLInputElement;
    const file = inputEl.files?.[0] ?? null;

    this.revokePreviewUrl();
    this.selectedFile.set(file);

    if (!file) {
      this.localPreviewUrl.set(null);
      return;
    }

    if (!file.type.startsWith('image/')) {
      this.errorMessage.set('Please select a valid image file (PNG, JPG, WEBP, etc.).');
      this.selectedFile.set(null);
      inputEl.value = '';
      return;
    }

    this.errorMessage.set(null);
    this.localPreviewUrl.set(URL.createObjectURL(file));
  }

  clearSelectedFile(fileInput?: HTMLInputElement): void {
    this.revokePreviewUrl();
    this.selectedFile.set(null);
    if (fileInput) {
      fileInput.value = '';
    }
  }

  onSubmit(): void {
    this.errorMessage.set(null);

    if (this.loadingListing()) return;

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const raw = this.form.getRawValue();
    const file = this.selectedFile();
    const editingId = this.editId();

    const buildRequest = (imageUrl: string | null): ListingRequest => ({
      productId: Number(raw.productId),
      name: raw.name.trim(),
      description: raw.description.trim() ? raw.description.trim() : null,
      price: Number(raw.price),
      stockQuantity: Number(raw.stockQuantity),
      imageUrl,
      condition: raw.condition,
      saleType: raw.saleType,
      auctionEndsAt:
        raw.saleType === 'auction' && raw.auctionEndsAt
          ? new Date(raw.auctionEndsAt).toISOString()
          : null,
    });

    const persistListing = (request: ListingRequest) =>
      editingId !== null
        ? this.api.replaceListing(editingId, request)
        : this.api.createListing(request);

    this.submitting.set(true);

    const request$ = file
      ? this.api.uploadListingImage(file).pipe(
          switchMap(({ imageUrl }) => {
            this.form.controls.imageUrl.setValue(imageUrl);
            return persistListing(buildRequest(imageUrl));
          })
        )
      : persistListing(buildRequest(raw.imageUrl.trim() ? raw.imageUrl.trim() : null));

    request$.pipe(finalize(() => this.submitting.set(false))).subscribe({
      next: (saved) => {
        void this.router.navigate(['/listings', saved.id]);
      },
      error: (err) => {
        this.errorMessage.set(
          typeof err?.error === 'string'
            ? err.error
            : err?.error?.error?.message ??
                (editingId !== null
                  ? 'Could not update listing. Check your upload and inputs.'
                  : 'Could not create listing. Check your upload and inputs.')
        );
      },
    });
  }

  onCancel(): void {
    const editingId = this.editId();
    if (editingId !== null) {
      void this.router.navigate(['/listings', editingId]);
      return;
    }
    void this.router.navigate(['/listings']);
  }

  hasError(controlName: keyof typeof this.form.controls, error: string): boolean {
    const control = this.form.controls[controlName];
    return control.touched && control.hasError(error);
  }

  ngOnDestroy(): void {
    this.revokePreviewUrl();
  }

  private revokePreviewUrl(): void {
    const current = this.localPreviewUrl();
    if (current) {
      URL.revokeObjectURL(current);
      this.localPreviewUrl.set(null);
    }
  }
}

function toDateTimeLocal(isoString: string | null | undefined): string {
  if (!isoString) return '';
  const date = new Date(isoString);
  if (Number.isNaN(date.getTime())) return '';
  const offsetMs = date.getTimezoneOffset() * 60_000;
  return new Date(date.getTime() - offsetMs).toISOString().slice(0, 16);
}