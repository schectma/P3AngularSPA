import { Component, computed, inject, input, output, signal } from '@angular/core';
import { ListingApiService } from '../../core/services/listing-api-service';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { ListingCondition, ListingRequest, ListingSummary, SaleType } from '../../core/models/listing.model';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { Product } from '../../core/models/product.model';
import { finalize, switchMap } from 'rxjs';
import { CommonModule } from '@angular/common';

@Component({
  imports: [CommonModule, ReactiveFormsModule],
  selector: 'app-create-listing',
  styleUrl: './create-listing.css',
  templateUrl: './create-listing.html',
})  
export class CreateListing {
  private readonly api = inject(ListingApiService);
  private readonly fb = inject(FormBuilder);
  private readonly router = inject(Router);

  readonly sellerId = input<number>(1);
  readonly listingCreated = output<ListingSummary>();

  readonly products = toSignal(this.api.getProducts(), { initialValue: [] as Product[] });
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

  readonly effectivePreviewImage = computed(
    () => this.localPreviewUrl() || this.previewValues().imageUrl || null
  );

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

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const raw = this.form.getRawValue();
    const file = this.selectedFile();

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

    this.submitting.set(true);

    const request$ = file
      ? this.api.uploadListingImage(file).pipe(
          switchMap(({ imageUrl }) => {
            this.form.controls.imageUrl.setValue(imageUrl);
            return this.api.createListing(buildRequest(imageUrl), this.sellerId());
          })
        )
      : this.api.createListing(
          buildRequest(raw.imageUrl.trim() ? raw.imageUrl.trim() : null),
          this.sellerId()
        );

    request$.pipe(finalize(() => this.submitting.set(false))).subscribe({
      next: (created) => {
        this.clearSelectedFile()
        this.listingCreated.emit(created);
        //void this.router.navigate(['/listings', created.id]);
        console.log("created listing");
      },
      error: (err) => {
        this.errorMessage.set(
          err?.error?.message ?? 'Could not create listing. Check your upload and inputs.'
        );
      },
    });
  }

  onCancel(): void {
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